import { Suspense, lazy, useEffect, useState } from "react";
import { motion, useReducedMotion } from "framer-motion";
import { ArrowRight, Eye, Lock, Shield, Sparkles } from "lucide-react";
import PhoneSimulator from "./components/PhoneSimulator";

const FocusSculpture3D = lazy(() => import("./components/FocusSculpture3D"));

const FEATURES = [
  {
    icon: Eye,
    title: "The 3-Second Rule",
    description:
      "Fast swipes under 3 seconds never inflate your count. Only deliberate views are logged by the deterministic timer.",
    accent: "#FFAE00",
  },
  {
    icon: Shield,
    title: "Calm Blocking Modes",
    description:
      "Choose Overlay Shield, Auto-Exit Back navigation, or Auto-Scroll Past independently for Instagram Reels and YouTube Shorts.",
    accent: "#FF8C00",
  },
  {
    icon: Lock,
    title: "Zero Internet Permission",
    description:
      "Your viewing activity stays strictly in a local Room SQLite database. The Accessibility Service is scoped solely to Instagram & YouTube.",
    accent: "#FF6B35",
  },
];

export default function App() {
  const prefersReducedMotion = useReducedMotion() ?? false;
  const [scrollProgress, setScrollProgress] = useState(0);

  useEffect(() => {
    const onScroll = () => {
      const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
      setScrollProgress(Math.min(1, Math.max(0, window.scrollY / max)));
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  const revealMotion = prefersReducedMotion
    ? {}
    : {
        initial: { opacity: 0, y: 20 },
        whileInView: { opacity: 1, y: 0 },
        viewport: { once: true, amount: 0.25 },
        transition: { duration: 0.55, ease: [0.22, 1, 0.36, 1] },
      };

  return (
    <div className="min-h-screen bg-[#FFFCF5] text-[#17130F]">
      {/* Minimal Glassmorphic Navigation Bar */}
      <header className="sticky top-0 z-50 bg-[#FFFCF5]/80 backdrop-blur-md border-b border-[#17130F]/5">
        <div className="max-w-6xl mx-auto px-6 h-16 flex items-center justify-between">
          <a href="#top" className="flex items-center gap-2.5 group">
            <span className="w-8 h-8 rounded-xl bg-gradient-to-br from-[#FFD700] via-[#FFAE00] to-[#FF6B35] flex items-center justify-center text-white shadow-sm">
              <Shield className="w-4 h-4" />
            </span>
            <span className="font-bold tracking-tight text-base text-[#17130F]">OPEN PAL</span>
          </a>

          <nav className="hidden md:flex items-center gap-8 text-sm font-medium text-[#82766A]">
            <a href="#top" className="hover:text-[#17130F] transition-colors">
              Overview
            </a>
            <a href="#simulator" className="hover:text-[#17130F] transition-colors">
              Live UI
            </a>
            <a href="#architecture" className="hover:text-[#17130F] transition-colors">
              Principles
            </a>
          </nav>

          <a
            href="#simulator"
            className="px-4 py-2 rounded-full bg-[#17130F] text-[#FFFCF5] text-xs font-semibold hover:bg-[#FF8C00] transition-colors"
          >
            Try Live UI
          </a>
        </div>
      </header>

      {/* Hero Section with Integrated 3D Sculpture */}
      <main id="top">
        <section className="max-w-6xl mx-auto px-6 pt-14 pb-20 lg:pt-20 lg:pb-28">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
            <motion.div
              className="lg:col-span-6 space-y-7"
              initial={prefersReducedMotion ? undefined : { opacity: 0, y: 18 }}
              animate={prefersReducedMotion ? undefined : { opacity: 1, y: 0 }}
              transition={{ duration: 0.65, ease: [0.22, 1, 0.36, 1] }}
            >
              <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white shadow-card text-xs font-medium text-[#82766A]">
                <Sparkles className="w-3.5 h-3.5 text-[#FF8C00]" />
                Open-Source Android Attention Companion
              </div>

              <h1 className="text-4xl sm:text-5xl lg:text-6xl font-bold tracking-tight text-[#17130F] leading-[1.08]">
                Mindful clarity for{" "}
                <span className="bg-gradient-to-r from-[#FFAE00] via-[#FF8C00] to-[#FF6B35] bg-clip-text text-transparent">
                  Reels &amp; Shorts.
                </span>
              </h1>

              <p className="text-base sm:text-lg text-[#82766A] leading-relaxed max-w-xl">
                A quiet floating widget that surfaces when you open Instagram or YouTube, counts
                short videos after 3 seconds of attention, and lets you block them cleanly.
              </p>

              <div className="flex flex-wrap items-center gap-4 pt-1">
                <a
                  href="#simulator"
                  className="inline-flex items-center gap-2 px-6 py-3.5 rounded-full bg-gradient-to-r from-[#FF8C00] to-[#FF6B35] text-white text-sm font-semibold shadow-warmGlow hover:translate-y-[-1px] transition-transform"
                >
                  Interactive App UI
                  <ArrowRight className="w-4 h-4" />
                </a>
                <a
                  href="#architecture"
                  className="inline-flex items-center gap-2 px-6 py-3.5 rounded-full bg-white text-[#17130F] text-sm font-semibold shadow-card hover:bg-[#FFF6E5] transition-colors"
                >
                  Explore Principles
                </a>
              </div>

              <div className="pt-4 grid grid-cols-3 gap-6 max-w-md border-t border-[#17130F]/8">
                <div>
                  <p className="text-xl font-bold text-[#17130F]">3s</p>
                  <p className="text-xs text-[#82766A]">Watch threshold</p>
                </div>
                <div>
                  <p className="text-xl font-bold text-[#17130F]">0</p>
                  <p className="text-xs text-[#82766A]">Cloud tracking</p>
                </div>
                <div>
                  <p className="text-xl font-bold text-[#17130F]">MIT</p>
                  <p className="text-xs text-[#82766A]">Open source</p>
                </div>
              </div>
            </motion.div>

            {/* 3D Hero Canvas */}
            <motion.div
              className="lg:col-span-6 h-[380px] sm:h-[460px] lg:h-[520px] relative"
              initial={prefersReducedMotion ? undefined : { opacity: 0, scale: 0.96 }}
              animate={prefersReducedMotion ? undefined : { opacity: 1, scale: 1 }}
              transition={{ duration: 0.8, ease: [0.22, 1, 0.36, 1] }}
            >
              <div className="absolute inset-8 rounded-full bg-gradient-to-tr from-[#FFD700]/20 via-[#FFB84C]/20 to-[#FF6B35]/15 blur-3xl pointer-events-none" />
              <Suspense
                fallback={
                  <div className="h-full w-full flex items-center justify-center text-sm text-[#82766A]">
                    Loading 3D Focus Orb...
                  </div>
                }
              >
                <FocusSculpture3D
                  scrollProgress={scrollProgress}
                  reducedMotion={prefersReducedMotion}
                />
              </Suspense>
            </motion.div>
          </div>
        </section>

        {/* Interactive App UI Showcase */}
        <section id="simulator" className="max-w-6xl mx-auto px-6 py-20 border-t border-[#17130F]/5">
          <motion.div {...revealMotion} className="text-center max-w-2xl mx-auto mb-14 space-y-3">
            <p className="text-xs font-semibold uppercase tracking-widest text-[#FF8C00]">
              Interactive Preview
            </p>
            <h2 className="text-3xl sm:text-4xl font-bold tracking-tight text-[#17130F]">
              Dashboard, Settings &amp; Floating Widget
            </h2>
            <p className="text-sm sm:text-base text-[#82766A]">
              Designed with warm ivory surfaces, crisp ink contrast, and restrained amber highlights.
            </p>
          </motion.div>

          <motion.div {...revealMotion}>
            <PhoneSimulator />
          </motion.div>
        </section>

        {/* Editorial Principles Section */}
        <section id="architecture" className="max-w-6xl mx-auto px-6 py-20 border-t border-[#17130F]/5">
          <motion.div {...revealMotion} className="max-w-xl mb-12 space-y-2.5">
            <p className="text-xs font-semibold uppercase tracking-widest text-[#FF6B35]">
              Built With Restraint
            </p>
            <h2 className="text-3xl font-bold tracking-tight text-[#17130F]">
              Private by architecture.
            </h2>
          </motion.div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-7">
            {FEATURES.map((item) => {
              const Icon = item.icon;
              return (
                <motion.div
                  key={item.title}
                  {...revealMotion}
                  whileHover={prefersReducedMotion ? undefined : { y: -4 }}
                  className="bg-white rounded-3xl p-7 shadow-card border border-[#17130F]/5 space-y-4"
                >
                  <div
                    className="w-11 h-11 rounded-2xl flex items-center justify-center"
                    style={{ backgroundColor: `${item.accent}1A`, color: item.accent }}
                  >
                    <Icon className="w-5 h-5" />
                  </div>
                  <h3 className="text-lg font-bold text-[#17130F]">{item.title}</h3>
                  <p className="text-sm text-[#82766A] leading-relaxed">{item.description}</p>
                </motion.div>
              );
            })}
          </div>
        </section>
      </main>

      {/* Minimal Editorial Footer */}
      <footer className="border-t border-[#17130F]/5 py-10">
        <div className="max-w-6xl mx-auto px-6 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-[#82766A]">
          <div className="flex items-center gap-2 font-semibold text-[#17130F]">
            <Shield className="w-4 h-4 text-[#FF8C00]" />
            OPEN PAL
          </div>
          <p>Warm &amp; Bright Design System • Local Room Storage • MIT License</p>
        </div>
      </footer>
    </div>
  );
}
