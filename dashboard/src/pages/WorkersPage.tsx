import React, { useEffect, useState, useCallback } from 'react';
import { Worker, fetchWorkers } from '../api/client';
import WorkerTable from '../components/WorkerTable';

const WorkersPage: React.FC = () => {
    const [workers, setWorkers] = useState<Worker[]>([]);
    const [loading, setLoading] = useState(true);

    const loadData = useCallback(async () => {
        try {
            const res = await fetchWorkers();
            setWorkers(res.data);
        } catch (err) {
            console.error('Failed to load workers:', err);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadData();
        const interval = setInterval(loadData, 5000);
        return () => clearInterval(interval);
    }, [loadData]);

    const activeCount = workers.filter(w => w.status === 'ACTIVE').length;
    const deadCount = workers.filter(w => w.status === 'DEAD').length;

    return (
        <div className="space-y-6">
            {/* Worker Stats */}
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div className="glass-card p-5 animate-slide-up">
                    <div className="flex items-center justify-between">
                        <div>
                            <p className="text-3xl font-bold text-white">{workers.length}</p>
                            <p className="text-sm text-slate-400 mt-1">Total Workers</p>
                        </div>
                        <div className="w-12 h-12 rounded-xl bg-blue-500/10 flex items-center justify-center">
                            <svg className="w-6 h-6 text-blue-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4" />
                            </svg>
                        </div>
                    </div>
                </div>

                <div className="glass-card p-5 animate-slide-up" style={{ animationDelay: '100ms' }}>
                    <div className="flex items-center justify-between">
                        <div>
                            <p className="text-3xl font-bold text-emerald-400">{activeCount}</p>
                            <p className="text-sm text-slate-400 mt-1">Active</p>
                        </div>
                        <div className="w-12 h-12 rounded-xl bg-emerald-500/10 flex items-center justify-center">
                            <svg className="w-6 h-6 text-emerald-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
                            </svg>
                        </div>
                    </div>
                </div>

                <div className="glass-card p-5 animate-slide-up" style={{ animationDelay: '200ms' }}>
                    <div className="flex items-center justify-between">
                        <div>
                            <p className="text-3xl font-bold text-red-400">{deadCount}</p>
                            <p className="text-sm text-slate-400 mt-1">Dead</p>
                        </div>
                        <div className="w-12 h-12 rounded-xl bg-red-500/10 flex items-center justify-center">
                            <svg className="w-6 h-6 text-red-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-2.5L13.732 4c-.77-.833-1.964-.833-2.732 0L3.34 16.5c-.77.833.192 2.5 1.732 2.5z" />
                            </svg>
                        </div>
                    </div>
                </div>
            </div>

            {/* Worker Table */}
            <div className="glass-card p-6">
                <h2 className="text-lg font-semibold text-white mb-4">Worker Nodes</h2>
                {loading ? (
                    <div className="flex justify-center py-12">
                        <div className="w-8 h-8 border-2 border-blue-500/30 border-t-blue-500 rounded-full animate-spin" />
                    </div>
                ) : (
                    <WorkerTable workers={workers} />
                )}
            </div>
        </div>
    );
};

export default WorkersPage;
