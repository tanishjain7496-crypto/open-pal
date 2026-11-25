import React, { Component, useEffect, useRef, useState } from "react";
import { Canvas, useFrame } from "@react-three/fiber";
import { ContactShadows, Environment, Float, Lightformer } from "@react-three/drei";
import * as THREE from "three";

interface FocusSculptureProps {
  scrollProgress: number;
  reducedMotion: boolean;
}

function SculptureRig({ scrollProgress, reducedMotion }: FocusSculptureProps) {
  const groupRef = useRef<THREE.Group>(null);
  const outerRingRef = useRef<THREE.Mesh>(null);
  const innerRingRef = useRef<THREE.Mesh>(null);
  const coreRef = useRef<THREE.Mesh>(null);
  const pointerTarget = useRef({ x: 0, y: 0 });

  useEffect(() => {
    const handlePointerMove = (event: PointerEvent) => {
      const nx = (event.clientX / window.innerWidth) * 2 - 1;
      const ny = -(event.clientY / window.innerHeight) * 2 + 1;
      pointerTarget.current = { x: nx * 0.24, y: ny * 0.16 };
    };
    window.addEventListener("pointermove", handlePointerMove, { passive: true });
    return () => window.removeEventListener("pointermove", handlePointerMove);
  }, []);

  useFrame((state, delta) => {
    if (!groupRef.current) return;
    const t = state.clock.getElapsedTime();

    if (!reducedMotion) {
      const targetRotY = pointerTarget.current.x + scrollProgress * 0.75 + t * 0.14;
      const targetRotX = -pointerTarget.current.y * 0.7 + scrollProgress * 0.25;
      groupRef.current.rotation.y = THREE.MathUtils.lerp(
        groupRef.current.rotation.y,
        targetRotY,
        Math.min(1, delta * 3.2),
      );
      groupRef.current.rotation.x = THREE.MathUtils.lerp(
        groupRef.current.rotation.x,
        targetRotX,
        Math.min(1, delta * 3.2),
      );

      if (outerRingRef.current) {
        outerRingRef.current.rotation.z += delta * 0.18;
        outerRingRef.current.rotation.x = Math.sin(t * 0.4) * 0.25 + 0.55;
      }
      if (innerRingRef.current) {
        innerRingRef.current.rotation.y -= delta * 0.24;
        innerRingRef.current.rotation.z = Math.cos(t * 0.35) * 0.3 - 0.6;
      }
      if (coreRef.current) {
        const pulse = 1 + Math.sin(t * 1.4) * 0.025;
        coreRef.current.scale.setScalar(pulse);
      }
    }
  });

  return (
    <Float
      speed={reducedMotion ? 0 : 1.6}
      rotationIntensity={reducedMotion ? 0 : 0.15}
      floatIntensity={reducedMotion ? 0 : 0.45}
    >
      <group ref={groupRef} position={[0, 0.1, 0]}>
        {/* Sculpted Warm Sunset-Amber Core */}
        <mesh ref={coreRef} castShadow>
          <sphereGeometry args={[1.02, 64, 64]} />
          <meshPhysicalMaterial
            color="#FF8C00"
            emissive="#FF6B35"
            emissiveIntensity={0.08}
            roughness={0.14}
            metalness={0.12}
            clearcoat={1}
            clearcoatRoughness={0.08}
            reflectivity={0.95}
          />
        </mesh>

        {/* Inner Translucent Apricot Halo */}
        <mesh scale={1.14}>
          <sphereGeometry args={[1.02, 48, 48]} />
          <meshPhysicalMaterial
            color="#FFB84C"
            transparent
            opacity={0.22}
            roughness={0.08}
            metalness={0.05}
            transmission={0.65}
            thickness={0.6}
            ior={1.35}
          />
        </mesh>

        {/* Outer Brushed Warm Yellow Orbital Ring */}
        <mesh ref={outerRingRef} rotation={[0.55, 0.2, 0]} castShadow>
          <torusGeometry args={[1.72, 0.075, 32, 128]} />
          <meshStandardMaterial
            color="#FFD700"
            metalness={0.86}
            roughness={0.18}
          />
        </mesh>

        {/* Secondary Honey Amber Precision Ring */}
        <mesh ref={innerRingRef} rotation={[-0.6, 0.45, 0.2]} castShadow>
          <torusGeometry args={[1.42, 0.052, 32, 128]} />
          <meshStandardMaterial
            color="#FFAE00"
            metalness={0.78}
            roughness={0.22}
          />
        </mesh>

        {/* Small Sunset Satellite Node (3-second beat marker) */}
        <mesh position={[1.72, 0.12, 0]}>
          <sphereGeometry args={[0.14, 32, 32]} />
          <meshStandardMaterial
            color="#FF6B35"
            metalness={0.35}
            roughness={0.18}
          />
        </mesh>
      </group>
    </Float>
  );
}

class CanvasErrorBoundary extends Component<
  { fallback: React.ReactNode; children: React.ReactNode },
  { hasError: boolean }
> {
  state = { hasError: false };
  static getDerivedStateFromError() {
    return { hasError: true };
  }
  render() {
    return this.state.hasError ? this.props.fallback : this.props.children;
  }
}

function StaticWarmFallback() {
  return (
    <div className="relative flex h-full w-full items-center justify-center">
      <div className="relative h-64 w-64 rounded-full bg-gradient-to-br from-[#FFD700] via-[#FFAE00] to-[#FF6B35] shadow-warmGlow flex items-center justify-center">
        <div className="h-44 w-44 rounded-full bg-[#FFFCF5]/35 backdrop-blur-md border border-white/50" />
      </div>
    </div>
  );
}

export default function FocusSculpture3D({
  scrollProgress,
  reducedMotion,
}: FocusSculptureProps) {
  const [webglReady, setWebglReady] = useState(true);

  useEffect(() => {
    try {
      const canvas = document.createElement("canvas");
      const gl = canvas.getContext("webgl2") || canvas.getContext("webgl");
      if (!gl) setWebglReady(false);
    } catch {
      setWebglReady(false);
    }
  }, []);

  if (!webglReady) {
    return <StaticWarmFallback />;
  }

  return (
    <CanvasErrorBoundary fallback={<StaticWarmFallback />}>
      <Canvas
        shadows
        dpr={[1, 2]}
        camera={{ position: [0, 0, 5.2], fov: 38 }}
        gl={{ antialias: true, alpha: true }}
        className="h-full w-full"
        aria-label="Interactive 3D warm amber orbital focus sculpture"
      >
        <ambientLight intensity={0.75} color="#FFF8E8" />
        <directionalLight
          position={[4, 5, 4]}
          intensity={1.7}
          color="#FFF3D6"
          castShadow
        />
        <pointLight position={[-4, -2, 3]} intensity={1.1} color="#FFD700" />
        <pointLight position={[3, -3, 2]} intensity={0.9} color="#FF6B35" />

        {/* Self-contained procedural lightformers (zero external HDR network dependency) */}
        <Environment resolution={256}>
          <Lightformer
            form="circle"
            intensity={2.4}
            color="#FFF8E6"
            position={[0, 4, 2]}
            scale={5}
          />
          <Lightformer
            form="rect"
            intensity={1.6}
            color="#FFD700"
            position={[-4, 1, 2]}
            scale={[4, 2, 1]}
          />
          <Lightformer
            form="rect"
            intensity={1.4}
            color="#FF6B35"
            position={[4, -1, 2]}
            scale={[4, 2, 1]}
          />
        </Environment>

        <SculptureRig scrollProgress={scrollProgress} reducedMotion={reducedMotion} />

        <ContactShadows
          position={[0, -2.05, 0]}
          opacity={0.22}
          scale={7}
          blur={2.8}
          far={4}
          color="#82766A"
        />
      </Canvas>
    </CanvasErrorBoundary>
  );
}
