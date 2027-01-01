"""在 Linux 使用独立临时 MySQL 8，验证升级、并发锁和清理边界。只使用合成数据。"""
import os
from pathlib import Path
import pwd
import subprocess
import sys
import tempfile
import time

root = Path(__file__).resolve().parents[3]
if len(sys.argv) != 2 or not __debug__:
    sys.exit('请使用 python3 check-consistency.py <MySQL 安装目录>，不要关闭断言')
base = Path(sys.argv[1]).resolve()
if (base / "lib/x86_64-linux-gnu").exists():
    os.environ["LD_LIBRARY_PATH"] = str(base / "lib/x86_64-linux-gnu")
with tempfile.TemporaryDirectory(prefix="nginxlens-mysql-test-") as temp:
    work = Path(temp)
    data = work / "data"
    socket = work / "mysql.sock"
    secure_files = work / "files"
    secure_files.mkdir()
    mysqld = [str(base / "sbin/mysqld"), "--no-defaults", f"--basedir={base}", f"--datadir={data}",
              "--skip-log-bin", f"--user={pwd.getpwuid(os.getuid()).pw_name}", "--mysqlx=OFF",
              f"--log-error={work / 'error.log'}", f"--socket={socket}", f"--pid-file={work / 'mysql.pid'}",
              "--skip-networking", f"--secure-file-priv={secure_files}", "--innodb-buffer-pool-size=32M"]
    subprocess.run(mysqld + ["--initialize-insecure"], check=True)
    server = subprocess.Popen(mysqld)
    mysql = [str(base / "bin/mysql"), "--no-defaults", "-uroot", f"--socket={socket}", "-N", "-B"]
    try:
        for _ in range(100):
            if subprocess.run(mysql + ["-e", "SELECT 1"], capture_output=True).returncode == 0:
                break
            if server.poll() is not None:
                raise RuntimeError((work / "error.log").read_text())
            time.sleep(0.1)
        else:
            raise TimeoutError("临时 MySQL 启动超时")

        def execute(sql):
            return subprocess.run(mysql, input=sql, text=True, encoding="utf-8", check=True,
                                  capture_output=True).stdout.strip()

        full = (root / 'deploy/nginxlens-init.sql').read_text(encoding='utf8')
        upgrade = (root / 'backend/doc/sql/034-consistency.sql').read_text(encoding='utf8')
        assert full.endswith(upgrade)
        assert full == (root / 'backend/doc/sql/nginxlens-init.sql').read_text(encoding='utf8')
        execute('CREATE DATABASE fresh CHARACTER SET utf8mb4; USE fresh;\n' + full)
        execute('CREATE DATABASE legacy CHARACTER SET utf8mb4; USE legacy;\n' + full[:-len(upgrade)])

        def db(sql):
            return execute('USE legacy;\n' + sql)

        db("""
            INSERT INTO nl_settings (tenant_id,visitor_hash_key) VALUES (42,TO_BASE64(REPEAT('x',32)));
            INSERT INTO nl_ip_area_rule (tenant_id,ip,country,area,behavior_tags)
            VALUES (42,'192.0.2.1','','','request_flood'),(43,'192.0.2.1','','','other');
            INSERT INTO nl_ip_behavior VALUES(42,1,'other');
        """)
        db("""
            INSERT INTO nl_metric_bucket (tenant_id,site_id,server_id,source_id,bucket_start,rule_version,
              request_count,page_view_count,status2xx_count,status3xx_count,status4xx_count,status5xx_count,other_status_count)
            VALUES (42,1,1,1,'2026-01-01 00:55:00',1,1,1,1,0,0,0,0),
                   (42,1,1,1,'2026-01-01 01:10:00',1,2,2,2,0,0,0,0),
                   (42,1,1,1,'2026-01-01 01:20:00',1,4,4,4,0,0,0,0),
                   (42,1,1,1,'2026-01-01 02:01:00',1,8,8,8,0,0,0,0),
                   (43,1,1,1,'2026-01-01 01:10:00',1,16,16,16,0,0,0,0);
            INSERT INTO nl_path_bucket (tenant_id,site_id,server_id,source_id,bucket_start,rule_version,
              path,path_hash,request_count,status4xx_count,status5xx_count,total_request_time_millis,timed_request_count)
            SELECT tenant_id,1,1,1,bucket_start,1,'/sample',REPEAT('a',64),request_count,0,0,0,0 FROM nl_metric_bucket;
            INSERT INTO nl_visitor_bucket
            SELECT id,'browser','chrome',request_count FROM nl_metric_bucket
            UNION ALL SELECT id,'region','_local',request_count FROM nl_metric_bucket;
        """)
        db(upgrade)
        assert db("SELECT COUNT(*),SUM(request_count) FROM nl_path_hour WHERE tenant_id=42").split() == ['3','15']
        assert db("SELECT COUNT(*),SUM(request_count) FROM nl_visitor_hour WHERE tenant_id=42").split() == ['3','15']
        assert db("SELECT SUM(request_count) FROM nl_visitor_hour WHERE tenant_id=43") == '16'
        assert db("SELECT COUNT(*) FROM nl_visitor_hour WHERE dimension='region'") == '0'
        print('PASS hourly path and visitor backfill, dynamic regions')
        tags = "SELECT behavior_tags FROM nl_ip_area_rule WHERE tenant_id=42 AND ip='192.0.2.1'"
        assert db(tags) == 'other,request_flood'
        assert db("SELECT COUNT(*) FROM nl_ip_behavior WHERE tenant_id=43 AND ip_rule_id=2") == '1'
        print('PASS fresh schema, upgrade, tenant-scoped tag repair')

        # 建立旧快照后让另一会话提交，再获取设置锁和 IP 行锁。
        with subprocess.Popen(mysql + ['--unbuffered', 'legacy'], stdin=subprocess.PIPE,
                              stdout=subprocess.PIPE, text=True) as session:
            def query(sql):
                session.stdin.write(sql + ';\n')
                session.stdin.flush()
                return session.stdout.readline().strip()

            assert query("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ; START TRANSACTION; "
                         "SELECT tenant_id FROM nl_settings WHERE tenant_id=42") == '42'
            db("""START TRANSACTION;
                SELECT tenant_id FROM nl_settings WHERE tenant_id=42 FOR UPDATE;
                UPDATE nl_ip_area_rule SET behavior_tags='other,request_flood,sensitive_path' WHERE id=1;
                INSERT INTO nl_ip_behavior VALUES(42,1,'sensitive_path');
                COMMIT;""")
            assert query('SELECT tenant_id FROM nl_settings WHERE tenant_id=42 FOR UPDATE') == '42'
            assert query(tags) == 'other,request_flood'
            assert query(tags + ' ORDER BY id FOR UPDATE') == 'other,request_flood,sensitive_path'
            assert query("COMMIT; SELECT 1") == '1'
            session.stdin.close()
        print('PASS consistent snapshot vs locking read')
        db("""
            INSERT INTO nl_request_detail (tenant_id,site_id,server_id,source_id,timestamp_epoch_millis,method,path,status,client_ip)
            VALUES (42,1,1,1,60000,'GET','/a',200,'192.0.2.1'),
                   (43,1,1,1,60000,'GET','/a',200,'192.0.2.1'),
                   (42,1,1,1,60001,'GET','/b',200,'192.0.2.1');
            INSERT INTO nl_request_clear_history VALUES
              (42,1,REPEAT('b',32),REPEAT('a',32),1,0),(42,1,REPEAT('a',32),REPEAT('a',32),1,1);
            DELETE FROM nl_request_detail WHERE tenant_id=42 AND site_id=1 AND id<=1 ORDER BY id LIMIT 2000;
        """)
        assert db("SELECT GROUP_CONCAT(id ORDER BY id) FROM nl_request_detail") == '2,3'
        assert db("""SELECT h.through_id,COALESCE(original.deleted_count,h.deleted_count)
            FROM nl_request_clear_history h LEFT JOIN nl_request_clear_history original
              ON original.tenant_id=h.tenant_id AND original.site_id=h.site_id AND original.request_id=h.task_id
            WHERE h.tenant_id=42 AND h.site_id=1 AND h.request_id=REPEAT('b',32) FOR UPDATE""").split() == ['1','1']
        assert db((root / 'backend/doc/sql/performance-check.sql').read_text(encoding='utf8')).splitlines()[-1] == '0'
        print('PASS receipt, fixed deletion boundary and monitoring SQL')
    except subprocess.CalledProcessError as e:
        print(str(e.stderr)[-360:])
        raise
    finally:
        server.terminate()
        server.wait(timeout=20)
