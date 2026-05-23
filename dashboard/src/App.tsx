import React, { useState } from 'react';
import { BrowserRouter, Routes, Route, NavLink } from 'react-router-dom';
import JobsPage from './pages/JobsPage';
import WorkersPage from './pages/WorkersPage';
import DeadLetterPage from './pages/DeadLetterPage';

const navItems = [
    { path: '/', label: 'Jobs', icon: '⚡' },
    { path: '/workers', label: 'Workers', icon: '🖥️' },
    { path: '/dead-letter', label: 'Dead Letter', icon: '💀' },
];

const App: React.FC = () => {
    return (
        <BrowserRouter>
            <div className="min-h-screen">
                {/* Top Navigation Bar */}
                <header className="sticky top-0 z-40 backdrop-blur-xl bg-surface-900/80 border-b border-slate-800/50">
                    <div className="max-w-7xl mx-auto px-4 sm:px-6">
                        <div className="flex items-center justify-between h-16">
                            {/* Logo */}
                            <div className="flex items-center gap-3">
                                <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-blue-500 to-indigo-600 flex items-center justify-center shadow-lg shadow-blue-500/20">
                                    <svg className="w-5 h-5 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
                                    </svg>
                                </div>
                                <div>
                                    <h1 className="text-lg font-bold text-white tracking-tight">Job Scheduler</h1>
                                    <p className="text-[10px] text-slate-500 -mt-0.5">Distributed • Fault-Tolerant</p>
                                </div>
                            </div>

                            {/* Navigation */}
                            <nav className="flex items-center gap-1">
                                {navItems.map((item) => (
                                    <NavLink
                                        key={item.path}
                                        to={item.path}
                                        end={item.path === '/'}
                                        className={({ isActive }) =>
                                            `flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium transition-all ${isActive
                                                ? 'bg-blue-500/10 text-blue-400 shadow-inner'
                                                : 'text-slate-400 hover:text-white hover:bg-slate-800/50'
                                            }`
                                        }
                                    >
                                        <span>{item.icon}</span>
                                        <span className="hidden sm:inline">{item.label}</span>
                                    </NavLink>
                                ))}
                            </nav>

                            {/* Status Indicator */}
                            <div className="flex items-center gap-2">
                                <div className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse-soft" />
                                <span className="text-xs text-slate-500 hidden md:inline">Live</span>
                            </div>
                        </div>
                    </div>
                </header>

                {/* Main Content */}
                <main className="max-w-7xl mx-auto px-4 sm:px-6 py-6">
                    <Routes>
                        <Route path="/" element={<JobsPage />} />
                        <Route path="/workers" element={<WorkersPage />} />
                        <Route path="/dead-letter" element={<DeadLetterPage />} />
                    </Routes>
                </main>
            </div>
        </BrowserRouter>
    );
};

export default App;
