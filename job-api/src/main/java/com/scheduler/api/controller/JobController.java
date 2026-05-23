package com.scheduler.api.controller;

import com.scheduler.api.dto.CreateJobRequest;
import com.scheduler.api.dto.JobResponse;
import com.scheduler.api.model.*;
import com.scheduler.api.repository.WorkerRepository;
import com.scheduler.api.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class JobController {

    private final JobService jobService;
    private final WorkerRepository workerRepository;

    // ──────────────────── Jobs ────────────────────

    @PostMapping("/jobs")
    public ResponseEntity<JobResponse> createJob(@Valid @RequestBody CreateJobRequest request) {
        JobResponse response = jobService.createJob(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/jobs")
    public ResponseEntity<List<JobResponse>> listJobs(
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) JobPriority priority) {
        return ResponseEntity.ok(jobService.getAllJobs(status, priority));
    }

    @GetMapping("/jobs/{id}")
    public ResponseEntity<JobResponse> getJob(@PathVariable UUID id) {
        return ResponseEntity.ok(jobService.getJobById(id));
    }

    @DeleteMapping("/jobs/{id}")
    public ResponseEntity<Void> cancelJob(@PathVariable UUID id) {
        jobService.cancelJob(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/jobs/{id}/requeue")
    public ResponseEntity<JobResponse> requeueJob(@PathVariable UUID id) {
        return ResponseEntity.ok(jobService.requeueJob(id));
    }

    // ──────────────────── Workers ────────────────────

    @GetMapping("/workers")
    public ResponseEntity<List<Worker>> listWorkers() {
        return ResponseEntity.ok(workerRepository.findAll());
    }

    // ──────────────────── Metrics ────────────────────

    @GetMapping("/metrics/queue-depth")
    public ResponseEntity<Map<String, Long>> getQueueDepth() {
        return ResponseEntity.ok(jobService.getQueueDepth());
    }

    @GetMapping("/metrics/job-stats")
    public ResponseEntity<Map<String, Long>> getJobStats() {
        return ResponseEntity.ok(jobService.getJobStats());
    }

    // ──────────────────── Dead Letter ────────────────────

    @GetMapping("/dead-letter")
    public ResponseEntity<List<DeadLetterJob>> getDeadLetterJobs() {
        return ResponseEntity.ok(jobService.getDeadLetterJobs());
    }

    // ──────────────────── Exception Handlers ────────────────────

    @ExceptionHandler(java.util.NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(java.util.NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleBadState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getMessage()));
    }
}
