import NeuroCore from '@/components/NeuroCore';
import AgentTerminal from '@/components/AgentTerminal';

export default function LandingPage() {
  return (
    <main className="min-h-screen relative py-20 px-6">
      {/* 3D Hero Section */}
      <section className="flex flex-col items-center justify-center text-center space-y-6">
        <div className="absolute top-0 left-0 w-full z-0 opacity-60">
          <NeuroCore />
        </div>
        
        <div className="relative z-10 pt-40">
          <h1 className="text-6xl md:text-8xl font-bold tracking-tighter text-gradient">
            NEURO-OS
          </h1>
          <p className="text-lg text-white/50 max-w-md mx-auto mt-4">
            The Agentic Operating System for Health, Fintech, and Global Trade.
          </p>
        </div>
      </section>

      {/* Terminal Section */}
      <section className="mt-32 relative z-10">
        <div className="text-center mb-12">
          <h2 className="text-blue-500 font-mono text-xs tracking-widest uppercase mb-2">Live Agent Processing</h2>
          <h3 className="text-3xl font-semibold">Autonomous Execution Engine</h3>
        </div>
        <AgentTerminal />
      </section>

      {/* Vertical Feature Grid */}
      <section className="mt-32 grid md:grid-cols-3 gap-6 max-w-6xl mx-auto z-10 relative">
        {['Health-Sync', 'Sentinel-Guard', 'Logistics-Flow'].map((title) => (
          <div key={title} className="glass-card p-8 hover:border-blue-500/50 transition-colors group cursor-pointer">
            <h4 className="text-xl font-bold mb-2 group-hover:text-blue-400 transition-colors">{title}</h4>
            <p className="text-white/40 text-sm">Autonomous agent integration for enterprise-scale {title.split('-')[0]} operations.</p>
          </div>
        ))}
      </section>
    </main>
  );
}