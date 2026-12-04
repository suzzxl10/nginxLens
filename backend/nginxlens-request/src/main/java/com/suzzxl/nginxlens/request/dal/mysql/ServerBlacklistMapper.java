package com.suzzxl.nginxlens.request.dal.mysql;

import org.apache.ibatis.annotations.*;
import java.util.List;
import com.suzzxl.nginxlens.request.service.BlacklistNetwork;

@Mapper
public interface ServerBlacklistMapper {
    record SyncState(String version, boolean complete, boolean readable, long syncedAt, long reportedAt) {}
    record IpServer(String ip, String serverName, String matchedCidr) {}

    @Insert("INSERT IGNORE INTO nl_server_blacklist_snapshot (tenant_id, server_id) VALUES (#{tenant}, #{server})")
    void ensure(@Param("tenant") Long tenant, @Param("server") Long server);

    @Select("SELECT version, complete, readable, synced_at, reported_at FROM nl_server_blacklist_snapshot WHERE tenant_id=#{tenant} AND server_id=#{server} FOR UPDATE")
    SyncState lock(@Param("tenant") Long tenant, @Param("server") Long server);

    @Update("UPDATE nl_server_blacklist_snapshot SET version=#{version}, complete=#{complete}, readable=b'1', synced_at=#{now}, reported_at=#{now} WHERE tenant_id=#{tenant} AND server_id=#{server}")
    void success(@Param("tenant") Long tenant, @Param("server") Long server, @Param("version") String version,
                 @Param("complete") boolean complete, @Param("now") long now);

    @Update("UPDATE nl_server_blacklist_snapshot SET readable=b'0', reported_at=#{now} WHERE tenant_id=#{tenant} AND server_id=#{server}")
    void failure(@Param("tenant") Long tenant, @Param("server") Long server, @Param("now") long now);

    @Delete("DELETE FROM nl_server_blacklist_ip WHERE tenant_id=#{tenant} AND server_id=#{server}")
    void deleteIps(@Param("tenant") Long tenant, @Param("server") Long server);

    @Insert("""
            <script>INSERT INTO nl_server_blacklist_ip (tenant_id, server_id, ip) VALUES
            <foreach collection="ips" item="ip" separator=",">(#{tenant}, #{server}, #{ip})</foreach>
            </script>
            """)
    void insertIps(@Param("tenant") Long tenant, @Param("server") Long server, @Param("ips") List<String> ips);

    @Insert("""
            INSERT IGNORE INTO nl_ip_area_rule (tenant_id, ip, country, area)
            SELECT tenant_id, ip, '', '' FROM nl_server_blacklist_ip
            WHERE tenant_id=#{tenant} AND server_id=#{server}
            """)
    void registerIps(@Param("tenant") Long tenant, @Param("server") Long server);

    @Select("SELECT cidr_version FROM nl_server_blacklist_snapshot WHERE tenant_id=#{tenant} AND server_id=#{server}")
    String cidrVersion(@Param("tenant") Long tenant, @Param("server") Long server);

    @Delete("DELETE FROM nl_server_blacklist_cidr WHERE tenant_id=#{tenant} AND server_id=#{server}")
    void deleteCidrs(@Param("tenant") Long tenant, @Param("server") Long server);

    @Insert("""
            <script>INSERT INTO nl_server_blacklist_cidr (tenant_id, server_id, cidr, first_ip, last_ip) VALUES
            <foreach collection="networks" item="net" separator=",">(#{tenant}, #{server}, #{net.cidr}, #{net.first}, #{net.last})</foreach>
            </script>
            """)
    void insertCidrs(@Param("tenant") Long tenant, @Param("server") Long server, @Param("networks") List<BlacklistNetwork> networks);

    @Update("UPDATE nl_server_blacklist_snapshot SET error_reason=#{reason}, cidr_version=#{version} WHERE tenant_id=#{tenant} AND server_id=#{server}")
    void setDetails(@Param("tenant") Long tenant, @Param("server") Long server,
                    @Param("reason") String reason, @Param("version") String version);

    @Select("""
            <script>SELECT b.ip, s.name AS server_name, NULL AS matched_cidr FROM nl_server_blacklist_ip b
            JOIN nl_server s ON s.id=b.server_id AND s.tenant_id=b.tenant_id AND s.deleted=b'0'
            WHERE b.tenant_id=#{tenant}
            <if test="server != null">AND b.server_id=#{server}</if>
            AND b.ip IN <foreach collection="ips" item="ip" open="(" separator="," close=")">#{ip}</foreach>
            UNION ALL
            SELECT a.ip, s.name AS server_name, MIN(c.cidr) AS matched_cidr FROM nl_ip_area_rule a
            JOIN nl_server_blacklist_cidr c ON c.tenant_id=a.tenant_id
              AND OCTET_LENGTH(INET6_ATON(a.ip))=OCTET_LENGTH(c.first_ip)
              AND INET6_ATON(a.ip) BETWEEN c.first_ip AND c.last_ip
            JOIN nl_server s ON s.id=c.server_id AND s.tenant_id=c.tenant_id AND s.deleted=b'0'
            WHERE a.tenant_id=#{tenant} AND a.deleted=b'0'
            <if test="server != null">AND c.server_id=#{server}</if>
            AND a.ip IN <foreach collection="ips" item="ip" open="(" separator="," close=")">#{ip}</foreach>
            GROUP BY a.ip, s.id, s.name
            ORDER BY server_name</script>
            """)
    List<IpServer> statuses(@Param("tenant") Long tenant, @Param("server") Long server, @Param("ips") List<String> ips);

    @Select("""
            <script>SELECT COUNT(*) FROM nl_server s LEFT JOIN nl_server_blacklist_snapshot b
            ON b.tenant_id=s.tenant_id AND b.server_id=s.id
            WHERE s.tenant_id=#{tenant} AND s.deleted=b'0'
            <if test="server != null">AND s.id=#{server}</if>
            AND (b.server_id IS NULL OR b.readable=b'0' OR b.complete=b'0' OR b.reported_at &lt; #{cutoff})</script>
            """)
    long unknownServers(@Param("tenant") Long tenant, @Param("server") Long server, @Param("cutoff") long cutoff);

    record ServerState(String serverId, String name, Boolean readable, Boolean complete, Long syncedAt, Long reportedAt,
                       String version, String confirmedVersion, String error) {}

    @Select("""
            <script>SELECT CAST(s.id AS CHAR) AS server_id, s.name, b.readable, b.complete, b.synced_at, b.reported_at,
            b.version, b.confirmed_version, b.error_reason AS error
            FROM nl_server s LEFT JOIN nl_server_blacklist_snapshot b ON b.tenant_id=s.tenant_id AND b.server_id=s.id
            WHERE s.tenant_id=#{tenant} AND s.deleted=b'0'
            <if test="server != null">AND s.id=#{server}</if>
            ORDER BY s.name, s.id</script>
            """)
    List<ServerState> states(@Param("tenant") Long tenant, @Param("server") Long server);

    @Update("""
            UPDATE nl_server_blacklist_snapshot SET confirmed_version=#{version}, confirmed_at=#{now}
            WHERE tenant_id=#{tenant} AND server_id=#{server} AND version=#{version}
              AND readable=b'1' AND reported_at >= #{cutoff}
            """)
    int confirmReload(@Param("tenant") Long tenant, @Param("server") Long server,
                      @Param("version") String version, @Param("now") long now, @Param("cutoff") long cutoff);
}
