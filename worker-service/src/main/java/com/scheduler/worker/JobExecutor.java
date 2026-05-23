package com.scheduler.worker;

import com.scheduler.worker.model.Job;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Pluggable job execution logic.
 * Dispatches based on job name to the appropriate handler.
 * Add new handlers by adding methods and registering them in the dispatch map.
 */
@Component
@Slf4j
public class JobExecutor {

    /**
     * Executes the given job based on its name/type.
     * Throws an exception on failure so the caller can handle retries.
     */
    public void execute(Job job) throws Exception {
        String jobName = job.getName();
        Map<String, Object> payload = job.getPayload();

        log.info("Executing job: id={}, name={}, payload={}", job.getId(), jobName, payload);

        switch (jobName) {
            case "send-email":
            case "send-invoice-email":
                handleSendEmail(payload);
                break;
            case "generate-report":
                handleGenerateReport(payload);
                break;
            case "data-sync":
                handleDataSync(payload);
                break;
            case "cleanup":
                handleCleanup(payload);
                break;
            default:
                handleDefault(job);
                break;
        }

        log.info("Job executed successfully: id={}, name={}", job.getId(), jobName);
    }

    private void handleSendEmail(Map<String, Object> payload) throws Exception {
        String recipientEmail = payload != null ? (String) payload.get("recipientEmail") : null;
        log.info("Simulating email send to: {}", recipientEmail);
        // Simulate processing time
        Thread.sleep(500);
    }

    private void handleGenerateReport(Map<String, Object> payload) throws Exception {
        String reportType = payload != null ? (String) payload.get("reportType") : "default";
        log.info("Simulating report generation: type={}", reportType);
        Thread.sleep(1000);
    }

    private void handleDataSync(Map<String, Object> payload) throws Exception {
        String source = payload != null ? (String) payload.get("source") : "unknown";
        log.info("Simulating data sync from: {}", source);
        Thread.sleep(800);
    }

    private void handleCleanup(Map<String, Object> payload) throws Exception {
        log.info("Simulating cleanup task");
        Thread.sleep(300);
    }

    private void handleDefault(Job job) throws Exception {
        log.info("Executing default handler for job: id={}, name={}", job.getId(), job.getName());
        Thread.sleep(500);
    }
}
