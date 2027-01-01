package com.suzzxl.nginxlens.request.service;

import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailClearMapper;
import com.suzzxl.nginxlens.request.dal.mysql.RequestDetailClearMapper.Job;
import com.suzzxl.nginxlens.settings.service.SettingsService;
import com.suzzxl.nginxlens.site.service.SiteService;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RequestDetailClearServiceTest {
    private final RequestDetailClearMapper mapper = mock(RequestDetailClearMapper.class);
    private final SettingsService settings = mock(SettingsService.class);
    private final SiteService sites = mock(SiteService.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final RequestDetailClearService service = new RequestDetailClearService(mapper, sites, settings, transactions);

    RequestDetailClearServiceTest() {
        when(transactions.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
    }

    @Test
    void backgroundDeleteKeepsBoundaryAndCommitsProgressWithEachPage() {
        when(mapper.lastId(0, 9)).thenReturn(7000L);
        Job task = service.start(9, null, null);
        assertEquals(7000, task.throughId());
        Job second = new Job(0, 9, task.taskId(), 7000, 2000, "running");
        when(mapper.pending()).thenReturn(List.of(task), List.of(second));
        when(mapper.find(0, 9, true)).thenReturn(task, second);
        when(mapper.deletePage(task)).thenReturn(2000);
        when(mapper.deletePage(second)).thenReturn(7);
        service.processPending();
        service.processPending();
        verify(mapper).save(second);
        verify(mapper).save(new Job(0, 9, task.taskId(), 7000, 2007, "done"));
        verify(transactions, times(3)).commit(any());
        verify(settings, times(1)).lockForTenant(0L);
        verify(sites).getSite(9L);
    }

    @Test
    void retryOnlyResumesTheMatchingFailedJob() {
        var running = new Job(0, 9, "one", 7000, 2000, "running");
        var failed = new Job(0, 9, "one", 7000, 2000, "failed");
        when(mapper.pending()).thenReturn(List.of(running));
        when(mapper.find(0, 9, true)).thenReturn(running, failed);
        when(mapper.deletePage(running)).thenThrow(new IllegalStateException());
        service.processPending();
        verify(transactions).rollback(any());
        verify(mapper).fail(running);
        assertEquals(failed, service.start(9, null, "other"));
        assertEquals(failed, service.start(9, null, null));
        assertEquals(running, service.start(9, null, "one"));
        verify(mapper).save(running);
        verify(mapper, never()).lastId(anyLong(), anyLong());
    }

    @Test
    void repeatedConfirmationNeverMovesBoundaryEvenAfterAnotherTask() {
        var done = new Job(0, 9, "a", 7000, 2007, "done");
        var later = new Job(0, 9, "b", 8000, 1000, "done");
        when(mapper.find(0, 9, true)).thenReturn(done, later);
        when(mapper.history(0, 9, "a")).thenReturn(done);
        assertEquals(done, service.start(9, "a", null));
        assertEquals(2007, service.clear(9, "a"));
        verify(mapper, never()).lastId(anyLong(), anyLong());
        verify(mapper, never()).deletePage(any());
    }

    @Test
    void secondConfirmationRemainsBoundToOriginalTaskAfterCompletion() {
        var running = new Job(0, 9, "a", 7000, 2000, "running");
        var done = new Job(0, 9, "a", 7000, 2010, "done");
        when(mapper.find(0, 9, true)).thenReturn(running, done);
        when(mapper.history(0, 9, "b")).thenReturn(null, running);
        assertEquals(running, service.start(9, "b", null));
        verify(mapper).archive("b", running);
        assertEquals(done, service.start(9, "b", null));
        verify(mapper, never()).lastId(anyLong(), anyLong());
    }

    @Test
    void newConfirmationArchivesCompletedTaskAndUsesFreshBoundary() {
        var done = new Job(0, 9, "a", 7000, 2007, "done");
        when(mapper.find(0, 9, true)).thenReturn(done);
        when(mapper.lastId(0, 9)).thenReturn(9000L);
        assertEquals(new Job(0, 9, "b", 9000, 0, "running"), service.start(9, "b", null));
        verify(mapper).archive("a", done);
    }

    @Test
    void anotherWorkerAdvancingTheTaskSkipsStalePage() {
        var pending = new Job(2, 3, "task", 9000, 0, "running");
        when(mapper.pending()).thenReturn(List.of(pending));
        when(mapper.find(2, 3, true)).thenReturn(new Job(2, 3, "task", 9000, 2000, "running"));
        service.processPending();
        verify(mapper, never()).deletePage(any());
    }
}
