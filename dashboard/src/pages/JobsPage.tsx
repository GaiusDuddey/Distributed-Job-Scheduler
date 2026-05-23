import React, { useEffect, useState, useCallback } from 'react';
import { Job, fetchJobs, createJob, cancelJob, requeueJob, fetchJobStats, fetchQueueDepth, CreateJobRequest } from '../api/client';
import JobCard from '../components/JobCard';
import QueueDepthChart from '../components/QueueDepthChart';

const statuses = ['ALL', 'PENDING', 'QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'DEAD'];
const priorities = ['ALL', 'CRITICAL', 'HIGH', 'NORMAL', 'LOW'];

const JobsPage: React.FC = () => {
    const [jobs, setJobs] = useState<Job[]>([]);
    const [stats, setStats] = useState<Record<string, number>>({});
    const [queueDepth, setQueueDepth] = useState<Record<string, number>>({});
    const [filterStatus, setFilterStatus] = useState('ALL');
    const [filterPriority, setFilterPriority] = useState('ALL');
    const [loading, setLoading] = useState(true);
    const [showCreateModal, setShowCreateModal] = useState(false);

    // Create form state
    const [newJob, setNewJob] = useState<CreateJobRequest>({
        name: '',
        scheduledAt: new Date().toISOString().slice(0, 16),
        priority: 'NORMAL',
        maxAttempts: 3,
        payload: {},
    });
    const [payloadStr, setPayloadStr] = useState('{}');

    const loadData = useCallback(async () => {
        try {
            const status = filterStatus === 'ALL' ? undefined : filterStatus;
            const priority = filterPriority === 'ALL' ? undefined : filterPriority;

            const [jobsRes, statsRes, depthRes] = await Promise.all([
                fetchJobs(status, priority),
                fetchJobStats(),
                fetchQueueDepth(),
            ]);

            setJobs(jobsRes.data);
            setStats(statsRes.data);
            setQueueDepth(depthRes.data);
        } catch (err) {
            console.error('Failed to load data:', err);
        } finally {
            setLoading(false);
        }
    }, [filterStatus, filterPriority]);

    useEffect(() => {
        loadData();
        const interval = setInterval(loadData, 5000);
        return () => clearInterval(interval);
    }, [loadData]);

    const handleCancel = async (id: string) => {
        try {
            await cancelJob(id);
            loadData();
        } catch (err) {
            console.error('Failed to cancel:', err);
        }
    };

    const handleRequeue = async (id: string) => {
        try {
            await requeueJob(id);
            loadData();
        } catch (err) {
            console.error('Failed to requeue:', err);
        }
    };

    const handleCreate = async (e: React.FormEvent) => {
        e.preventDefault();
        try {
            let payload = {};
            try { payload = JSON.parse(payloadStr); } catch { }

            await createJob({
                ...newJob,
                scheduledAt: new Date(newJob.scheduledAt).toISOString(),
                payload,
            });

            setShowCreateModal(false);
            setNewJob({ name: '', scheduledAt: new Date().toISOString().slice(0, 16), priority: 'NORMAL', maxAttempts: 3, payload: {} });
            setPayloadStr('{}');
            loadData();
        } catch (err) {
            console.error('Failed to create job:', err);
        }
    };

    const totalJobs = Object.values(stats).reduce((a, b) => a + b, 0);

    return (
        <div className="space-y-6">
            {/* Stats Overview */}
            <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4">
                {statuses.filter(s => s !== 'ALL').map(status => (
                    <div key={status} className="glass-card p-4 text-center animate-slide-up">
                        <p className="text-2xl font-bold text-white">{stats[status] || 0}</p>
                        <p className="text-xs text-slate-400 mt-1 uppercase tracking-wider">{status}</p>
                    </div>
                ))}
            </div>

            {/* Queue Depth Chart */}
            <div className="glass-card p-6">
                <h2 className="text-lg font-semibold text-white mb-4">Queue Depth</h2>
                <QueueDepthChart data={queueDepth} />
            </div>

            {/* Filters and Create */}
            <div className="flex flex-wrap items-center gap-3">
                <div className="flex items-center gap-2">
                    <label className="text-sm text-slate-400">Status:</label>
                    <select
                        value={filterStatus}
                        onChange={(e) => setFilterStatus(e.target.value)}
                        className="bg-slate-800 text-slate-300 text-sm rounded-lg px-3 py-1.5 border border-slate-700 focus:outline-none focus:border-blue-500"
                    >
                        {statuses.map(s => <option key={s} value={s}>{s}</option>)}
                    </select>
                </div>
                <div className="flex items-center gap-2">
                    <label className="text-sm text-slate-400">Priority:</label>
                    <select
                        value={filterPriority}
                        onChange={(e) => setFilterPriority(e.target.value)}
                        className="bg-slate-800 text-slate-300 text-sm rounded-lg px-3 py-1.5 border border-slate-700 focus:outline-none focus:border-blue-500"
                    >
                        {priorities.map(p => <option key={p} value={p}>{p}</option>)}
                    </select>
                </div>

                <div className="flex-1" />

                <button
                    onClick={() => setShowCreateModal(true)}
                    className="px-4 py-2 bg-gradient-to-r from-blue-600 to-indigo-600 text-white text-sm font-medium rounded-lg hover:from-blue-500 hover:to-indigo-500 transition-all shadow-lg shadow-blue-500/20"
                >
                    + Create Job
                </button>
            </div>

            {/* Job List */}
            {loading ? (
                <div className="flex justify-center py-12">
                    <div className="w-8 h-8 border-2 border-blue-500/30 border-t-blue-500 rounded-full animate-spin" />
                </div>
            ) : (
                <div className="space-y-3">
                    {jobs.length === 0 ? (
                        <div className="glass-card p-12 text-center">
                            <p className="text-slate-500 text-lg">No jobs found</p>
                            <p className="text-slate-600 text-sm mt-1">Create a job to get started</p>
                        </div>
                    ) : (
                        jobs.map(job => (
                            <JobCard
                                key={job.id}
                                job={job}
                                onCancel={handleCancel}
                                onRequeue={handleRequeue}
                            />
                        ))
                    )}
                </div>
            )}

            {/* Create Job Modal */}
            {showCreateModal && (
                <div className="fixed inset-0 bg-black/60 backdrop-blur-sm flex items-center justify-center z-50">
                    <div className="glass-card p-6 w-full max-w-lg mx-4 animate-slide-up">
                        <h2 className="text-xl font-bold text-white mb-4">Create New Job</h2>
                        <form onSubmit={handleCreate} className="space-y-4">
                            <div>
                                <label className="text-sm text-slate-400">Job Name *</label>
                                <input
                                    type="text"
                                    required
                                    value={newJob.name}
                                    onChange={e => setNewJob({ ...newJob, name: e.target.value })}
                                    className="w-full mt-1 bg-slate-800 text-white text-sm rounded-lg px-3 py-2 border border-slate-700 focus:outline-none focus:border-blue-500"
                                    placeholder="e.g. send-invoice-email"
                                />
                            </div>
                            <div className="grid grid-cols-2 gap-4">
                                <div>
                                    <label className="text-sm text-slate-400">Priority</label>
                                    <select
                                        value={newJob.priority}
                                        onChange={e => setNewJob({ ...newJob, priority: e.target.value })}
                                        className="w-full mt-1 bg-slate-800 text-slate-300 text-sm rounded-lg px-3 py-2 border border-slate-700 focus:outline-none focus:border-blue-500"
                                    >
                                        {priorities.filter(p => p !== 'ALL').map(p => <option key={p} value={p}>{p}</option>)}
                                    </select>
                                </div>
                                <div>
                                    <label className="text-sm text-slate-400">Max Attempts</label>
                                    <input
                                        type="number"
                                        min={1}
                                        max={20}
                                        value={newJob.maxAttempts}
                                        onChange={e => setNewJob({ ...newJob, maxAttempts: parseInt(e.target.value) })}
                                        className="w-full mt-1 bg-slate-800 text-white text-sm rounded-lg px-3 py-2 border border-slate-700 focus:outline-none focus:border-blue-500"
                                    />
                                </div>
                            </div>
                            <div>
                                <label className="text-sm text-slate-400">Scheduled At *</label>
                                <input
                                    type="datetime-local"
                                    required
                                    value={newJob.scheduledAt}
                                    onChange={e => setNewJob({ ...newJob, scheduledAt: e.target.value })}
                                    className="w-full mt-1 bg-slate-800 text-white text-sm rounded-lg px-3 py-2 border border-slate-700 focus:outline-none focus:border-blue-500"
                                />
                            </div>
                            <div>
                                <label className="text-sm text-slate-400">Payload (JSON)</label>
                                <textarea
                                    rows={3}
                                    value={payloadStr}
                                    onChange={e => setPayloadStr(e.target.value)}
                                    className="w-full mt-1 bg-slate-800 text-white text-sm rounded-lg px-3 py-2 border border-slate-700 focus:outline-none focus:border-blue-500 font-mono"
                                    placeholder='{"key": "value"}'
                                />
                            </div>
                            <div className="flex gap-3 justify-end pt-2">
                                <button
                                    type="button"
                                    onClick={() => setShowCreateModal(false)}
                                    className="px-4 py-2 text-sm text-slate-400 hover:text-white transition-colors"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    className="px-6 py-2 bg-gradient-to-r from-blue-600 to-indigo-600 text-white text-sm font-medium rounded-lg hover:from-blue-500 hover:to-indigo-500 transition-all"
                                >
                                    Create
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
};

export default JobsPage;
