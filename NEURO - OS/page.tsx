"use client";
import React, { useState, useEffect, useRef } from 'react';
import { Canvas, useFrame } from '@react-three/fiber';
import { motion, AnimatePresence } from 'framer-motion';
import * as THREE from 'three';

// 3D ORB COMPONENT
function NeuroCore() {
  const meshRef = useRef<THREE.Mesh>(null);
  useFrame((state) => {
    if (meshRef.current) {
      meshRef.current.rotation.y += 0.005;
      meshRef.current.scale.setScalar(1 + Math.sin(state.clock.elapsedTime) * 0.05);
    }
  });

  return (
    <mesh ref={meshRef}>
      <icosahedronGeometry args={[2, 15]} />
      <meshStandardMaterial 
        color="#007AFF" 
        wireframe 
        emissive="#007AFF" 
        emissiveIntensity={0.8} 
      />
    </mesh>
  );
}

export default function NeuroOS() {
  const [terminalStep, setTerminalStep] = useState(0);
  const thoughts = [
    "Initializing Neuro-OS Core...",
    "Scanning Fintech Network for anomalies...",
    "Suspicious MoMo pattern detected: ID 0244-XXX",
    "Executing Autonomous Block... Status: SECURED",
  ];

  useEffect(() => {
    const timer = setInterval(() => {
      setTerminalStep((s) => (s < thoughts.length - 1 ? s + 1 : s));
    }, 2500);
    return () => clearInterval(timer);
  }, []);

  return (
    <main className="relative min-h-screen w-full flex flex-col items-center justify-center p-8">
      {/* 3D BACKGROUND */}
      <div className="absolute inset-0 z-0">
        <Canvas>
          <ambientLight intensity={1} />
          <pointLight position={[10, 10, 10]} />
          <NeuroCore />
        </Canvas>
      </div>

      {/* UI OVERLAY */}
      <div className="z-10 w-full max-w-4xl space-y-12">
        <motion.div 
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="text-center"
        >
          <h1 className="text-7xl font-bold tracking-tighter mb-4 text-white">NEURO-OS</h1>
          <p className="text-xl text-slate-400">The First Vertical AI Agentic Operating System.</p>
        </motion.div>

        {/* AGENT TERMINAL */}
        <div className="glass-panel p-6 shadow-2xl relative overflow-hidden">
          <div className="flex items-center gap-2 mb-4">
            <div className="w-3 h-3 rounded-full bg-red-500/50" />
            <div className="w-3 h-3 rounded-full bg-yellow-500/50" />
            <div className="w-3 h-3 rounded-full bg-green-500/50" />
            <span className="ml-4 text-xs font-mono text-white/30 uppercase tracking-[0.2em]">Agent Execution Terminal</span>
          </div>
          
          <div className="font-mono text-sm min-h-[100px] space-y-2">
            <AnimatePresence>
              {thoughts.slice(0, terminalStep + 1).map((text, i) => (
                <motion.p 
                  key={i}
                  initial={{ opacity: 0, x: -10 }}
                  animate={{ opacity: 1, x: 0 }}
                  className={i === terminalStep ? "text-[#007AFF]" : "text-white/60"}
                >
                  <span className="mr-2 text-white/20">[{new Date().toLocaleTimeString()}]</span>
                  {text}
                </motion.p>
              ))}
            </AnimatePresence>
            <motion.span 
              animate={{ opacity: [1, 0] }} 
              transition={{ repeat: Infinity, duration: 0.8 }}
              className="inline-block w-2 h-4 bg-[#007AFF] ml-1"
            />
          </div>
        </div>

        {/* CTAs */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {["Healthcare", "Fintech", "Logistics"].map((sector) => (
            <button key={sector} className="glass-panel py-4 hover:bg-white/10 transition-all text-sm font-semibold tracking-widest uppercase">
              {sector}
            </button>
          ))}
        </div>
      </div>
    </main>
  );
}