import React from 'react';
import { Worker } from '../api/client';
import StatusBadge from './StatusBadge';

interface WorkerTableProps {
    workers: Worker[];
}

const WorkerTable: React.FC<WorkerTableProps> = ({ workers }) => {
    const formatDate = (dateStr: string | null) => {
        if (!dateStr) return '—';
        return new Date(dateStr).toLocaleString();
    };

    const getTimeSince = (dateStr: string | null) => {
        if (!dateStr) return '—';
        const diff = Date.now() - new Date(dateStr).getTime();
        if (diff < 10000) return 'Just now';
        if (diff < 60000) return `${Math.floor(diff / 1000)}s ago`;
        if (diff < 3600000) return `${Math.floor(diff / 60000)}m ago`;
        return `${Math.floor(diff / 3600000)}h ago`;
    };

    return (
        <div className="overflow-x-auto">
            <table className="w-full">
                <thead>
                    <tr className="border-b border-slate-700/50">
                        <th className="text-left py-3 px-4 text-xs font-semibold text-slate-400 uppercase tracking-wider">Hostname</th>
                        <th className="text-left py-3 px-4 text-xs font-semibold text-slate-400 uppercase tracking-wider">Status</th>
                        <th className="text-left py-3 px-4 text-xs font-semibold text-slate-400 uppercase tracking-wider">Registered</th>
                        <th className="text-left py-3 px-4 text-xs font-semibold text-slate-400 uppercase tracking-wider">Last Heartbeat</th>
                    </tr>
                </thead>
                <tbody>
                    {workers.map((worker) => (
                        <tr
                            key={worker.id}
                            className="border-b border-slate-800/50 hover:bg-slate-800/30 transition-colors"
                        >
                            <td className="py-3 px-4">
                                <div>
                                    <p className="text-sm font-medium text-white">{worker.hostname}</p>
                                    <p className="text-xs text-slate-500 font-mono">{worker.id}</p>
                                </div>
                            </td>
                            <td className="py-3 px-4">
                                <StatusBadge status={worker.status} size="sm" />
                            </td>
                            <td className="py-3 px-4 text-sm text-slate-400">
                                {formatDate(worker.registeredAt)}
                            </td>
                            <td className="py-3 px-4">
                                <span className={`text-sm ${worker.status === 'ACTIVE' ? 'text-emerald-400' : 'text-slate-500'}`}>
                                    {getTimeSince(worker.lastHeartbeat)}
                                </span>
                            </td>
                        </tr>
                    ))}
                    {workers.length === 0 && (
                        <tr>
                            <td colSpan={4} className="py-8 text-center text-slate-500">
                                No workers registered
                            </td>
                        </tr>
                    )}
                </tbody>
            </table>
        </div>
    );
};

export default WorkerTable;
