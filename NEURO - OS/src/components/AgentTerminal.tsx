"use client";
import { motion, AnimatePresence } from 'framer-motion';
import { useState, useEffect } from 'react';

const LOGS = [
  { status: "AUTH", msg: "Establishing HIPAA-Compliant Tunnel..." },
  { status: "SCAN", msg: "Analyzing MoMo transaction clusters for Ghana region..." },
  { status: "RISK", msg: "Anomaly detected: Velocity spike in Account ID: 055..." },
  { status: "EXEC", msg: "Initiating Autonomous Block via Bank API... Success." },
];

export default function AgentTerminal() {
  const [index, setIndex] = useState(0);

  useEffect(() => {
    const interval = setInterval(() => {
      setIndex((prev) => (prev < LOGS.length - 1 ? prev + 1 : prev));
    }, 3000);
    return () => clearInterval(interval);
  }, []);

  return (
    <div className="glass-card p-6 font-mono text-sm w-full max-w-2xl mx-auto">
      <div className="flex gap-2 mb-4">
        <div className="w-3 h-3 rounded-full bg-red-500/20 border border-red-500/50" />
        <div className="w-3 h-3 rounded-full bg-yellow-500/20 border border-yellow-500/50" />
        <div className="w-3 h-3 rounded-full bg-green-500/20 border border-green-500/50" />
      </div>
      <div className="space-y-3">
        <AnimatePresence>
          {LOGS.slice(0, index + 1).map((log, i) => (
            <motion.div 
              key={i}
              initial={{ opacity: 0, x: -10 }}
              animate={{ opacity: 1, x: 0 }}
              className="flex gap-4"
            >
              <span className="text-blue-500">[{log.status}]</span>
              <span className="text-white/80">{log.msg}</span>
            </motion.div>
          ))}
        </AnimatePresence>
        <motion.div 
          animate={{ opacity: [0, 1, 0] }} 
          transition={{ repeat: Infinity, duration: 1 }}
          className="w-2 h-4 bg-blue-500 inline-block"
        />
      </div>
    </div>
  );
}