import React from 'react';

interface StatusBadgeProps {
    status: string;
    size?: 'sm' | 'md' | 'lg';
}

const statusConfig: Record<string, { bg: string; text: string; dot: string; glow: string }> = {
    PENDING: { bg: 'bg-amber-500/10', text: 'text-amber-400', dot: 'bg-amber-400', glow: 'shadow-amber-500/20' },
    QUEUED: { bg: 'bg-blue-500/10', text: 'text-blue-400', dot: 'bg-blue-400', glow: 'shadow-blue-500/20' },
    RUNNING: { bg: 'bg-indigo-500/10', text: 'text-indigo-400', dot: 'bg-indigo-400', glow: 'shadow-indigo-500/20' },
    COMPLETED: { bg: 'bg-emerald-500/10', text: 'text-emerald-400', dot: 'bg-emerald-400', glow: 'shadow-emerald-500/20' },
    FAILED: { bg: 'bg-red-500/10', text: 'text-red-400', dot: 'bg-red-400', glow: 'shadow-red-500/20' },
    DEAD: { bg: 'bg-gray-500/10', text: 'text-gray-400', dot: 'bg-gray-400', glow: 'shadow-gray-500/20' },
    ACTIVE: { bg: 'bg-emerald-500/10', text: 'text-emerald-400', dot: 'bg-emerald-400', glow: 'shadow-emerald-500/20' },
    INACTIVE: { bg: 'bg-amber-500/10', text: 'text-amber-400', dot: 'bg-amber-400', glow: 'shadow-amber-500/20' },
};

const sizeClasses = {
    sm: 'px-2 py-0.5 text-xs',
    md: 'px-3 py-1 text-sm',
    lg: 'px-4 py-1.5 text-base',
};

const StatusBadge: React.FC<StatusBadgeProps> = ({ status, size = 'md' }) => {
    const config = statusConfig[status] || statusConfig.PENDING;

    return (
        <span
            className={`inline-flex items-center gap-1.5 rounded-full font-semibold tracking-wide ${config.bg} ${config.text} ${sizeClasses[size]} shadow-sm ${config.glow}`}
        >
            <span className={`w-1.5 h-1.5 rounded-full ${config.dot} ${status === 'RUNNING' ? 'animate-pulse-soft' : ''}`} />
            {status}
        </span>
    );
};

export default StatusBadge;
