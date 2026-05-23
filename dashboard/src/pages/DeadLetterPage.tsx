import React, { useEffect, useState, useCallback } from 'react';
import { DeadLetterJob, fetchDeadLetterJobs, requeueJob } from '../api/client';
import StatusBadge from '../components/StatusBadge';

const DeadLetterPage: React.FC = () => {
    const [dlqJobs, setDlqJobs] = useState<DeadLetterJob[]>([]);
    const [loading, setLoading] = useState(true);

    const loadData = useCallback(async () => {
        try {
            const res = await fetchDeadLetterJobs();
            setDlqJobs(res.data);
        } catch (err) {
            console.error('Failed to load dead letter jobs:', err);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadData();
        const interval = setInterval(loadData, 10000);
        return () => clearInterval(interval);
    }, [loadData]);

    const handleRequeue = async (originalJobId: string) => {
        try {
            await requeueJob(originalJobId);
            loadData();
        } catch (err) {
            console.error('Failed to requeue:', err);
        }
    };

    const formatDate = (dateStr: string | null) => {
        if (!dateStr) return '—';
        return new Date(dateStr).toLocaleString();
    };

    return (
        <div className="space-y-6">
            {/* Header Stats */}
            <div className="glass-card p-5 animate-slide-up">
                <div className="flex items-center justify-between">
                    <div>
                        <p className="text-3xl font-bold text-white">{dlqJobs.length}</p>
                        <p className="text-sm text-slate-400 mt-1">Dead Letter Queue Items</p>
                    </div>
                    <div className="w-12 h-12 rounded-xl bg-red-500/10 flex items-center justify-center">
                        <svg className="w-6 h-6 text-red-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                        </svg>
                    </div>
                </div>
            </div>

            {/* DLQ List */}
            {loading ? (
                <div className="flex justify-center py-12">
                    <div className="w-8 h-8 border-2 border-blue-500/30 border-t-blue-500 rounded-full animate-spin" />
                </div>
            ) : dlqJobs.length === 0 ? (
                <div className="glass-card p-12 text-center">
                    <p className="text-slate-500 text-lg">Dead letter queue is empty</p>
                    <p className="text-slate-600 text-sm mt-1">Jobs that exhaust all retries will appear here</p>
                </div>
            ) : (
                <div className="space-y-3">
                    {dlqJobs.map((dlq) => (
                        <div key={dlq.id} className="glass-card border-l-4 border-l-red-500 p-5 animate-fade-in">
                            <div className="flex items-start justify-between mb-3">
                                <div className="flex-1 min-w-0">
                                    <p className="text-xs text-slate-500 font-mono">DLQ ID: {dlq.id}</p>
                                    <p className="text-xs text-slate-500 font-mono mt-0.5">Original Job: {dlq.originalJobId}</p>
                                </div>
                                <StatusBadge status="DEAD" size="sm" />
                            </div>

                            {dlq.failureReason && (
                                <div className="mt-3 p-3 rounded-lg bg-red-500/10 border border-red-500/20">
                                    <p className="text-xs text-slate-500 mb-1">Failure Reason</p>
                                    <p className="text-sm text-red-400 font-mono">{dlq.failureReason}</p>
                                </div>
                            )}

                            {dlq.payload && Object.keys(dlq.payload).length > 0 && (
                                <div className="mt-3 p-3 rounded-lg bg-slate-800/60">
                                    <p className="text-xs text-slate-500 mb-1">Payload</p>
                                    <pre className="text-xs text-slate-400 font-mono overflow-x-auto">
                                        {JSON.stringify(dlq.payload, null, 2)}
                                    </pre>
                                </div>
                            )}

                            <div className="flex items-center justify-between mt-4">
                                <p className="text-xs text-slate-500">
                                    Failed at: {formatDate(dlq.failedAt)}
                                </p>
                                <button
                                    onClick={() => handleRequeue(dlq.originalJobId)}
                                    className="px-4 py-1.5 text-sm font-medium rounded-lg bg-blue-500/10 text-blue-400 border border-blue-500/20 hover:bg-blue-500/20 transition-all"
                                >
                                    ↺ Requeue
                                </button>
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
};

export default DeadLetterPage;
