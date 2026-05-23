import React from 'react';
import { Job } from '../api/client';
import StatusBadge from './StatusBadge';

interface JobCardProps {
    job: Job;
    onCancel?: (id: string) => void;
    onRequeue?: (id: string) => void;
}

const priorityColors: Record<string, string> = {
    CRITICAL: 'border-l-red-500',
    HIGH: 'border-l-orange-500',
    NORMAL: 'border-l-blue-500',
    LOW: 'border-l-slate-500',
};

const JobCard: React.FC<JobCardProps> = ({ job, onCancel, onRequeue }) => {
    const formatDate = (dateStr: string | null) => {
        if (!dateStr) return '—';
        return new Date(dateStr).toLocaleString();
    };

    return (
        <div
            className={`glass-card border-l-4 ${priorityColors[job.priority] || 'border-l-blue-500'} p-5 animate-fade-in`}
        >
            <div className="flex items-start justify-between mb-3">
                <div className="flex-1 min-w-0">
                    <h3 className="text-lg font-semibold text-white truncate">{job.name}</h3>
                    <p className="text-xs text-slate-400 mt-0.5 font-mono">{job.id}</p>
                </div>
                <div className="flex items-center gap-2 ml-3">
                    <span className="text-xs px-2 py-0.5 rounded-full bg-slate-700/60 text-slate-300 font-medium">
                        {job.priority}
                    </span>
                    <StatusBadge status={job.status} size="sm" />
                </div>
            </div>

            <div className="grid grid-cols-2 md:grid-cols-4 gap-3 text-sm">
                <div>
                    <span className="text-slate-500 text-xs">Scheduled</span>
                    <p className="text-slate-300 mt-0.5">{formatDate(job.scheduledAt)}</p>
                </div>
                <div>
                    <span className="text-slate-500 text-xs">Attempts</span>
                    <p className="text-slate-300 mt-0.5">{job.attemptCount} / {job.maxAttempts}</p>
                </div>
                <div>
                    <span className="text-slate-500 text-xs">Started</span>
                    <p className="text-slate-300 mt-0.5">{formatDate(job.startedAt)}</p>
                </div>
                <div>
                    <span className="text-slate-500 text-xs">Completed</span>
                    <p className="text-slate-300 mt-0.5">{formatDate(job.completedAt)}</p>
                </div>
            </div>

            {job.lastError && (
                <div className="mt-3 p-2 rounded-lg bg-red-500/10 border border-red-500/20">
                    <p className="text-xs text-red-400 font-mono truncate">{job.lastError}</p>
                </div>
            )}

            {job.payload && Object.keys(job.payload).length > 0 && (
                <div className="mt-3 p-2 rounded-lg bg-slate-800/60">
                    <p className="text-xs text-slate-500 mb-1">Payload</p>
                    <pre className="text-xs text-slate-400 font-mono overflow-x-auto">
                        {JSON.stringify(job.payload, null, 2)}
                    </pre>
                </div>
            )}

            <div className="flex gap-2 mt-4">
                {(job.status === 'PENDING' || job.status === 'QUEUED') && onCancel && (
                    <button
                        onClick={() => onCancel(job.id)}
                        className="px-3 py-1.5 text-xs font-medium rounded-lg bg-red-500/10 text-red-400 border border-red-500/20 hover:bg-red-500/20 transition-all"
                    >
                        Cancel
                    </button>
                )}
                {job.status === 'DEAD' && onRequeue && (
                    <button
                        onClick={() => onRequeue(job.id)}
                        className="px-3 py-1.5 text-xs font-medium rounded-lg bg-blue-500/10 text-blue-400 border border-blue-500/20 hover:bg-blue-500/20 transition-all"
                    >
                        Requeue
                    </button>
                )}
            </div>
        </div>
    );
};

export default JobCard;
