"use client";
import { useRef } from 'react';
import { Canvas, useFrame } from '@react-three/fiber';
import * as THREE from 'three';

function Sphere() {
  const meshRef = useRef<THREE.Mesh>(null);

  useFrame((state) => {
    if (meshRef.current) {
      // Rotation logic
      meshRef.current.rotation.x += 0.001;
      meshRef.current.rotation.y += 0.002;
      // Pulsing logic
      const s = 1 + Math.sin(state.clock.elapsedTime * 1.5) * 0.05;
      meshRef.current.scale.set(s, s, s);
    }
  });

  return (
    <mesh ref={meshRef}>
      <icosahedronGeometry args={[2.2, 12]} />
      <meshStandardMaterial 
        color="#007AFF" 
        wireframe 
        transparent 
        opacity={0.4}
        emissive="#007AFF"
        emissiveIntensity={0.5}
      />
    </mesh>
  );
}

export default function NeuroCore() {
  return (
    <div className="h-[500px] w-full">
      <Canvas camera={{ position: [0, 0, 5] }}>
        <ambientLight intensity={0.5} />
        <pointLight position={[10, 10, 10]} />
        <Sphere />
      </Canvas>
    </div>
  );
}