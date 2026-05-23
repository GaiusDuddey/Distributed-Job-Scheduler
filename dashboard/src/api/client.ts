import axios from 'axios';

const API_BASE = '/api/v1';

const client = axios.create({
    baseURL: API_BASE,
    headers: {
        'Content-Type': 'application/json',
    },
});

// ─── Jobs ────────────────────────────────────────────

export interface Job {
    id: string;
    name: string;
    payload: Record<string, any> | null;
    status: 'PENDING' | 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'FAILED' | 'DEAD';
    priority: 'LOW' | 'NORMAL' | 'HIGH' | 'CRITICAL';
    scheduledAt: string;
    createdAt: string;
    updatedAt: string;
    startedAt: string | null;
    completedAt: string | null;
    workerId: string | null;
    attemptCount: number;
    maxAttempts: number;
    lastError: string | null;
    nextRetryAt: string | null;
}

export interface CreateJobRequest {
    name: string;
    payload?: Record<string, any>;
    priority?: string;
    scheduledAt: string;
    maxAttempts?: number;
}

export const fetchJobs = (status?: string, priority?: string) => {
    const params = new URLSearchParams();
    if (status) params.set('status', status);
    if (priority) params.set('priority', priority);
    return client.get<Job[]>(`/jobs?${params.toString()}`);
};

export const fetchJobById = (id: string) =>
    client.get<Job>(`/jobs/${id}`);

export const createJob = (data: CreateJobRequest) =>
    client.post<Job>('/jobs', data);

export const cancelJob = (id: string) =>
    client.delete(`/jobs/${id}`);

export const requeueJob = (id: string) =>
    client.post<Job>(`/jobs/${id}/requeue`);

// ─── Workers ─────────────────────────────────────────

export interface Worker {
    id: string;
    hostname: string;
    status: 'ACTIVE' | 'INACTIVE' | 'DEAD';
    registeredAt: string;
    lastHeartbeat: string | null;
}

export const fetchWorkers = () =>
    client.get<Worker[]>('/workers');

// ─── Metrics ─────────────────────────────────────────

export const fetchQueueDepth = () =>
    client.get<Record<string, number>>('/metrics/queue-depth');

export const fetchJobStats = () =>
    client.get<Record<string, number>>('/metrics/job-stats');

// ─── Dead Letter ─────────────────────────────────────

export interface DeadLetterJob {
    id: string;
    originalJobId: string;
    payload: Record<string, any> | null;
    failureReason: string | null;
    failedAt: string;
}

export const fetchDeadLetterJobs = () =>
    client.get<DeadLetterJob[]>('/dead-letter');

export default client;
