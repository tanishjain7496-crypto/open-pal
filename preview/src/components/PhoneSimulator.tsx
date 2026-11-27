import React, { useEffect, useRef, useState } from "react";
import { motion } from "framer-motion";
import {
  Ban,
  CheckCircle2,
  FastForward,
  LayoutDashboard,
  Lock,
  PlayCircle,
  Settings,
  Shield,
  SlidersHorizontal,
} from "lucide-react";
import BrainPalMascot, { getBrainMood } from "./BrainPalMascot";

type SimTab = "dashboard" | "settings";
type TimeRange = "Today" | "7 Days" | "30 Days" | "All Time";
type BlockMode = "OVERLAY_SHIELD" | "AUTO_EXIT" | "AUTO_SCROLL";

const WEEKLY_DATA = [
  { day: "Thu", ig: 10, yt: 5 },
  { day: "Fri", ig: 15, yt: 7 },
  { day: "Sat", ig: 19, yt: 9 },
  { day: "Sun", ig: 14, yt: 4 },
  { day: "Mon", ig: 8, yt: 3 },
  { day: "Tue", ig: 12, yt: 6 },
];

export default function PhoneSimulator() {
  const [tab, setTab] = useState<SimTab>("dashboard");
  const [range, setRange] = useState<TimeRange>("Today");
  const [igCount, setIgCount] = useState(14);
  const [ytCount, setYtCount] = useState(6);
  const [blockedCount, setBlockedCount] = useState(4);
  const [igBlocked, setIgBlocked] = useState(false);
  const [ytBlocked, setYtBlocked] = useState(false);
  const [widgetEnabled, setWidgetEnabled] = useState(true);
  const [thresholdSec, setThresholdSec] = useState(3);
  const [dailyLimit, setDailyLimit] = useState(30);
  const [blockMode, setBlockMode] = useState<BlockMode>("OVERLAY_SHIELD");

  const [activeApp, setActiveApp] = useState<"IG" | "YT">("IG");
  const [widgetExpanded, setWidgetExpanded] = useState(false);
  const [timerProgress, setTimerProgress] = useState<number | null>(null);
  const [shieldPlatform, setShieldPlatform] = useState<"Instagram" | "YouTube" | null>(null);
  const [simLog, setSimLog] = useState("ForegroundApp: com.instagram.android");

  // Draggable widget coordinates inside the phone frame
  const [widgetPos, setWidgetPos] = useState({ x: 18, y: 112 });
  const dragRef = useRef<{
    dragging: boolean;
    moved: boolean;
    startX: number;
    startY: number;
    origX: number;
    origY: number;
  }>({ dragging: false, moved: false, startX: 0, startY: 0, origX: 0, origY: 0 });
  const timersRef = useRef<number[]>([]);

  useEffect(() => {
    return () => {
      timersRef.current.forEach((id) => window.clearTimeout(id));
    };
  }, []);

  const rangeMultiplier =
    range === "Today" ? 1 : range === "7 Days" ? 5 : range === "30 Days" ? 18 : 42;
  const displayedIg = igCount * rangeMultiplier;
  const displayedYt = ytCount * rangeMultiplier;
  const displayedTotal = displayedIg + displayedYt;
  const approxMin = Math.max(1, Math.round((displayedTotal * 18) / 60));
  const todayTotal = igCount + ytCount;
  const isHardLocked = todayTotal >= 300;
  const effectiveIgBlocked = isHardLocked || igBlocked;
  const effectiveYtBlocked = isHardLocked || ytBlocked;
  const selectedBrainState = getBrainMood(displayedTotal);
  const todayBrainState = getBrainMood(todayTotal);

  useEffect(() => {
    if (isHardLocked) {
      setIgBlocked(true);
      setYtBlocked(true);
    }
  }, [isHardLocked]);

  const maxWeekly = Math.max(
    ...WEEKLY_DATA.map((d) => d.ig + d.yt),
    igCount + ytCount,
    1,
  );

  const clearScheduled = () => {
    timersRef.current.forEach((id) => window.clearTimeout(id));
    timersRef.current = [];
  };

  const simulateWatch = (platform: "IG" | "YT", durationSec: number) => {
    clearScheduled();
    setActiveApp(platform);
    const label = platform === "IG" ? "Instagram Reel" : "YouTube Short";

    if ((platform === "IG" && effectiveIgBlocked) || (platform === "YT" && effectiveYtBlocked)) {
      triggerShield(platform === "IG" ? "Instagram" : "YouTube");
      return;
    }

    setSimLog(`${label} active — running ${thresholdSec}s watch rule...`);
    setTimerProgress(15);

    const step1 = window.setTimeout(() => setTimerProgress(60), 280);
    const step2 = window.setTimeout(() => {
      if (durationSec >= thresholdSec) {
        setTimerProgress(100);
        if (platform === "IG") setIgCount((c) => c + 1);
        else setYtCount((c) => c + 1);
        setSimLog(`Watched ${durationSec.toFixed(1)}s (>= ${thresholdSec}s) -> Counted +1 ${label}`);
      } else {
        setTimerProgress(32);
        setSimLog(`Scrolled at ${durationSec.toFixed(1)}s (< ${thresholdSec}s) -> Timer reset, ignored`);
      }
      const clearBar = window.setTimeout(() => setTimerProgress(null), 450);
      timersRef.current.push(clearBar);
    }, 750);

    timersRef.current.push(step1, step2);
  };

  const triggerShield = (platform: "Instagram" | "YouTube") => {
    setBlockedCount((b) => b + 1);
    setShieldPlatform(platform);
    setWidgetExpanded(false);
    setSimLog(`${platform} Shield active (${blockMode})`);
  };

  const handleWidgetPointerDown = (e: React.PointerEvent) => {
    dragRef.current = {
      dragging: true,
      moved: false,
      startX: e.clientX,
      startY: e.clientY,
      origX: widgetPos.x,
      origY: widgetPos.y,
    };
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  };

  const handleWidgetPointerMove = (e: React.PointerEvent) => {
    if (!dragRef.current.dragging) return;
    const dx = e.clientX - dragRef.current.startX;
    const dy = e.clientY - dragRef.current.startY;
    if (Math.abs(dx) > 4 || Math.abs(dy) > 4) {
      dragRef.current.moved = true;
    }
    setWidgetPos({
      x: Math.max(10, Math.min(240, dragRef.current.origX + dx)),
      y: Math.max(52, Math.min(590, dragRef.current.origY + dy)),
    });
  };

  const handleWidgetPointerUp = () => {
    if (dragRef.current.dragging && !dragRef.current.moved) {
      setWidgetExpanded((prev) => !prev);
    }
    dragRef.current.dragging = false;
  };

  return (
    <div className="flex flex-col lg:flex-row items-center justify-center gap-10 lg:gap-14">
      {/* Warm & Bright Android Device Frame */}
      <div className="relative w-[364px] h-[744px] rounded-[44px] bg-[#FFFCF5] border-[10px] border-[#17130F] shadow-soft overflow-hidden flex flex-col">
        {/* Android Status Bar */}
        <div className="h-8 px-6 flex items-center justify-between text-[11px] font-medium text-[#82766A] bg-[#FFFCF5] shrink-0">
          <span>17:45</span>
          <div className="w-16 h-3.5 rounded-full bg-[#17130F]/10" />
          <span>100%</span>
        </div>

        {/* App Top Bar */}
        <div className="px-5 py-3 bg-[#FFFCF5] flex items-center justify-between shrink-0">
          <div className="flex items-center gap-2.5">
            <div className="w-7 h-7 rounded-xl bg-gradient-to-br from-[#FFAE00] to-[#FF6B35] flex items-center justify-center text-white shadow-sm">
              <Shield className="w-3.5 h-3.5" />
            </div>
            <span className="font-bold text-sm tracking-tight text-[#17130F]">
              {tab === "dashboard" ? "OPEN PAL" : "Settings"}
            </span>
          </div>
          <span className="text-[11px] font-medium text-[#82766A] flex items-center gap-1.5">
            <span className="w-2 h-2 rounded-full bg-[#FF8C00]" />
            On-Device
          </span>
        </div>

        {/* Scrollable Screen Body (Only Dashboard + Settings; no History/Export) */}
        <div className="flex-1 overflow-y-auto no-scrollbar px-4 pb-20 space-y-3.5">
          {tab === "dashboard" ? (
            <>
              {/* Active Status Banner */}
              <div className="p-3.5 rounded-2xl bg-[#FFAE00]/15 flex items-center gap-3">
                <CheckCircle2 className="w-4 h-4 text-[#FF8C00] shrink-0" />
                <div>
                  <p className="text-xs font-semibold text-[#17130F]">
                    {widgetEnabled ? "Floating Widget Ready" : "Monitoring Active"}
                  </p>
                  <p className="text-[11px] text-[#82766A]">
                    Counting after {thresholdSec}s • Scoped to IG &amp; YT
                  </p>
                </div>
              </div>

              {/* Range Filter Chips */}
              <div className="flex gap-1.5 overflow-x-auto no-scrollbar py-0.5">
                {(["Today", "7 Days", "30 Days", "All Time"] as TimeRange[]).map((item) => (
                  <button
                    key={item}
                    onClick={() => setRange(item)}
                    className={`px-3 py-1 rounded-full text-[11px] font-medium transition-colors whitespace-nowrap ${
                      range === item
                        ? "bg-[#FF8C00] text-white shadow-sm"
                        : "bg-white text-[#82766A] hover:text-[#17130F]"
                    }`}
                  >
                    {item}
                  </button>
                ))}
              </div>

              {/* Hero Metric Card with Brain Pal Mood */}
              <div className="p-5 rounded-3xl bg-gradient-to-br from-[#FFD700]/22 via-[#FFB84C]/22 to-[#FF6B35]/16 bg-white shadow-card">
                <div className="flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <p className="text-[11px] font-medium text-[#82766A]">
                      {range} • Brain Pal: <span className="font-semibold text-[#17130F]">{selectedBrainState.label}</span>
                    </p>
                    <p className="text-4xl font-bold tracking-tight text-[#17130F] mt-1">
                      {displayedTotal}
                    </p>
                    <p className="text-[11px] text-[#82766A] mt-0.5 leading-snug">
                      {selectedBrainState.subtitle}
                    </p>
                  </div>
                  <div className="shrink-0">
                    <BrainPalMascot mood={selectedBrainState.mood} size={74} />
                  </div>
                </div>
                <div className="mt-3 pt-2.5 border-t border-[#17130F]/8 flex items-center justify-between text-[11px]">
                  <span className="font-semibold text-[#FF6B35]">
                    {thresholdSec}s+ rule • ~{approxMin}m
                  </span>
                  <span className="text-[#82766A]">Blocked {blockedCount}x</span>
                </div>
              </div>

              {/* Hard Lock Banner */}
              {isHardLocked && (
                <div className="p-3.5 rounded-2xl bg-[#FF6B35]/12 flex items-start gap-2.5">
                  <Lock className="w-4 h-4 text-[#FF6B35] shrink-0 mt-0.5" />
                  <div>
                    <p className="text-xs font-bold text-[#FF6B35]">
                      Daily Limit Reached — Hard Locked
                    </p>
                    <p className="text-[11px] text-[#82766A] leading-snug">
                      300+ Reels &amp; Shorts today. Unblocking is disabled until midnight.
                    </p>
                  </div>
                </div>
              )}

              {/* Instagram Reels Card */}
              <div className="p-4 rounded-2xl bg-white shadow-card space-y-2.5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="w-9 h-9 rounded-full bg-[#FF8C00]/12 flex items-center justify-center text-[#FF8C00]">
                      <PlayCircle className="w-4 h-4" />
                    </div>
                    <div>
                      <p className="text-xs font-semibold text-[#17130F]">Instagram Reels</p>
                      <p className="text-[11px] text-[#82766A]">
                        {displayedIg} seen ({igCount} today)
                      </p>
                    </div>
                  </div>
                  <button
                    role="switch"
                    aria-checked={effectiveIgBlocked}
                    aria-label="Block Instagram Reels"
                    disabled={isHardLocked}
                    onClick={() => {
                      if (isHardLocked) return;
                      const next = !igBlocked;
                      setIgBlocked(next);
                      setSimLog(`Instagram Reels blocking: ${next ? "ON" : "OFF"}`);
                    }}
                    className={`w-10 h-6 rounded-full p-0.5 transition-colors ${
                      isHardLocked
                        ? "bg-[#FF6B35]/80 cursor-not-allowed"
                        : effectiveIgBlocked
                          ? "bg-[#FF8C00]"
                          : "bg-[#17130F]/15"
                    }`}
                  >
                    <div
                      className={`w-5 h-5 rounded-full bg-white shadow transition-transform ${
                        effectiveIgBlocked ? "translate-x-4" : "translate-x-0"
                      }`}
                    />
                  </button>
                </div>
                {dailyLimit > 0 && (
                  <div className="space-y-1">
                    <div className="flex justify-between text-[10px] text-[#82766A]">
                      <span>Daily limit</span>
                      <span>
                        {igCount} / {dailyLimit}
                      </span>
                    </div>
                    <div className="h-1.5 w-full rounded-full bg-[#FF8C00]/15 overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#FF8C00] transition-all"
                        style={{ width: `${Math.min(100, (igCount / dailyLimit) * 100)}%` }}
                      />
                    </div>
                  </div>
                )}
              </div>

              {/* YouTube Shorts Card */}
              <div className="p-4 rounded-2xl bg-white shadow-card space-y-2.5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="w-9 h-9 rounded-full bg-[#FF6B35]/12 flex items-center justify-center text-[#FF6B35]">
                      <PlayCircle className="w-4 h-4" />
                    </div>
                    <div>
                      <p className="text-xs font-semibold text-[#17130F]">YouTube Shorts</p>
                      <p className="text-[11px] text-[#82766A]">
                        {displayedYt} seen ({ytCount} today)
                      </p>
                    </div>
                  </div>
                  <button
                    role="switch"
                    aria-checked={effectiveYtBlocked}
                    aria-label="Block YouTube Shorts"
                    disabled={isHardLocked}
                    onClick={() => {
                      if (isHardLocked) return;
                      const next = !ytBlocked;
                      setYtBlocked(next);
                      setSimLog(`YouTube Shorts blocking: ${next ? "ON" : "OFF"}`);
                    }}
                    className={`w-10 h-6 rounded-full p-0.5 transition-colors ${
                      isHardLocked
                        ? "bg-[#FF6B35]/80 cursor-not-allowed"
                        : effectiveYtBlocked
                          ? "bg-[#FF6B35]"
                          : "bg-[#17130F]/15"
                    }`}
                  >
                    <div
                      className={`w-5 h-5 rounded-full bg-white shadow transition-transform ${
                        effectiveYtBlocked ? "translate-x-4" : "translate-x-0"
                      }`}
                    />
                  </button>
                </div>
                {dailyLimit > 0 && (
                  <div className="space-y-1">
                    <div className="flex justify-between text-[10px] text-[#82766A]">
                      <span>Daily limit</span>
                      <span>
                        {ytCount} / {dailyLimit}
                      </span>
                    </div>
                    <div className="h-1.5 w-full rounded-full bg-[#FF6B35]/15 overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#FF6B35] transition-all"
                        style={{ width: `${Math.min(100, (ytCount / dailyLimit) * 100)}%` }}
                      />
                    </div>
                  </div>
                )}
              </div>

              {/* 7-Day Activity Bar Chart */}
              <div className="p-4 rounded-2xl bg-white shadow-card space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-[#17130F]">Last 7 Days</span>
                  <div className="flex items-center gap-3 text-[10px] text-[#82766A]">
                    <span className="flex items-center gap-1">
                      <span className="w-2 h-2 rounded-full bg-[#FF8C00]" /> Reels
                    </span>
                    <span className="flex items-center gap-1">
                      <span className="w-2 h-2 rounded-full bg-[#FF6B35]" /> Shorts
                    </span>
                  </div>
                </div>
                <div className="h-24 flex items-end justify-between gap-2 pt-2 border-b border-[#17130F]/10">
                  {[...WEEKLY_DATA, { day: "Today", ig: igCount, yt: ytCount }].map((bar) => {
                    const igH = Math.round((bar.ig / maxWeekly) * 76);
                    const ytH = Math.round((bar.yt / maxWeekly) * 76);
                    return (
                      <div key={bar.day} className="flex-1 flex flex-col items-center justify-end h-full">
                        <div className="w-4 flex flex-col justify-end rounded-t-md overflow-hidden">
                          <div className="w-full bg-[#FF8C00]" style={{ height: `${igH}px` }} />
                          <div className="w-full bg-[#FF6B35]" style={{ height: `${ytH}px` }} />
                        </div>
                        <span
                          className={`text-[9px] mt-1.5 ${
                            bar.day === "Today"
                              ? "font-bold text-[#FF8C00]"
                              : "text-[#82766A]"
                          }`}
                        >
                          {bar.day}
                        </span>
                      </div>
                    );
                  })}
                </div>
              </div>
            </>
          ) : (
            <>
              {/* Settings Tab */}
              <div className="p-4 rounded-2xl bg-white shadow-card flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold text-[#17130F]">Floating Counter Widget</p>
                  <p className="text-[11px] text-[#82766A]">
                    Appears on Instagram &amp; YouTube
                  </p>
                </div>
                <button
                  role="switch"
                  aria-checked={widgetEnabled}
                  aria-label="Toggle Floating Counter Widget"
                  onClick={() => setWidgetEnabled((v) => !v)}
                  className={`w-10 h-6 rounded-full p-0.5 transition-colors ${
                    widgetEnabled ? "bg-[#FF8C00]" : "bg-[#17130F]/15"
                  }`}
                >
                  <div
                    className={`w-5 h-5 rounded-full bg-white shadow transition-transform ${
                      widgetEnabled ? "translate-x-4" : "translate-x-0"
                    }`}
                  />
                </button>
              </div>

              <div className="p-4 rounded-2xl bg-white shadow-card space-y-2.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-[#17130F]">View Count Threshold</span>
                  <span className="font-bold text-[#FF8C00]">{thresholdSec} seconds</span>
                </div>
                <input
                  type="range"
                  min={1}
                  max={10}
                  value={thresholdSec}
                  onChange={(e) => setThresholdSec(Number(e.target.value))}
                  aria-label="View Count Threshold Seconds"
                  className="w-full accent-[#FF8C00] cursor-pointer"
                />
                <p className="text-[11px] text-[#82766A]">
                  Clips scrolled past faster than {thresholdSec}s are ignored.
                </p>
              </div>

              <div className="p-4 rounded-2xl bg-white shadow-card space-y-2.5">
                <p className="text-xs font-semibold text-[#17130F]">Blocking Behavior</p>
                {(
                  [
                    ["OVERLAY_SHIELD", "Overlay Shield", "Covers Reels/Shorts with a calm block card"],
                    ["AUTO_EXIT", "Auto-Exit (Back)", "Automatically navigates Back on open"],
                    ["AUTO_SCROLL", "Auto-Scroll Past", "Swipes past short-form clips"],
                  ] as const
                ).map(([mode, title, desc]) => (
                  <button
                    key={mode}
                    onClick={() => setBlockMode(mode)}
                    className={`w-full text-left p-2.5 rounded-xl transition-colors flex items-start gap-2.5 ${
                      blockMode === mode ? "bg-[#FFAE00]/15" : "hover:bg-[#FFFCF5]"
                    }`}
                  >
                    <span
                      className={`mt-0.5 w-3.5 h-3.5 rounded-full border-2 flex items-center justify-center shrink-0 ${
                        blockMode === mode ? "border-[#FF8C00]" : "border-[#82766A]/50"
                      }`}
                    >
                      {blockMode === mode && (
                        <span className="w-1.5 h-1.5 rounded-full bg-[#FF8C00]" />
                      )}
                    </span>
                    <div>
                      <p className="text-xs font-medium text-[#17130F]">{title}</p>
                      <p className="text-[10px] text-[#82766A]">{desc}</p>
                    </div>
                  </button>
                ))}
              </div>

              <div className="p-4 rounded-2xl bg-white shadow-card space-y-2">
                <p className="text-xs font-semibold text-[#17130F]">Daily Goal per Platform</p>
                <div className="flex flex-wrap gap-1.5">
                  {[0, 15, 30, 50, 100].map((val) => (
                    <button
                      key={val}
                      onClick={() => setDailyLimit(val)}
                      className={`px-3 py-1 rounded-full text-[11px] font-medium ${
                        dailyLimit === val
                          ? "bg-[#FF8C00] text-white"
                          : "bg-[#FFFCF5] text-[#82766A]"
                      }`}
                    >
                      {val === 0 ? "Off" : val}
                    </button>
                  ))}
                </div>
              </div>
            </>
          )}
        </div>

        {/* Bottom Navigation Bar (Dashboard & Settings only) */}
        <nav className="h-16 bg-white/95 backdrop-blur-md border-t border-[#17130F]/5 flex items-center justify-around px-4 shrink-0">
          <button
            onClick={() => setTab("dashboard")}
            className={`flex flex-col items-center gap-1 px-5 py-1.5 rounded-2xl transition-colors ${
              tab === "dashboard" ? "bg-[#FFAE00]/18 text-[#FF8C00]" : "text-[#82766A]"
            }`}
          >
            <LayoutDashboard className="w-4 h-4" />
            <span className="text-[10px] font-semibold">Dashboard</span>
          </button>
          <button
            onClick={() => setTab("settings")}
            className={`flex flex-col items-center gap-1 px-5 py-1.5 rounded-2xl transition-colors ${
              tab === "settings" ? "bg-[#FFAE00]/18 text-[#FF8C00]" : "text-[#82766A]"
            }`}
          >
            <Settings className="w-4 h-4" />
            <span className="text-[10px] font-semibold">Settings</span>
          </button>
        </nav>

        {/* Draggable Warm & Bright Floating Overlay Widget */}
        {widgetEnabled && !shieldPlatform && (
          <div
            onPointerDown={handleWidgetPointerDown}
            onPointerMove={handleWidgetPointerMove}
            onPointerUp={handleWidgetPointerUp}
            style={{ left: widgetPos.x, top: widgetPos.y }}
            className="absolute z-30 cursor-grab active:cursor-grabbing select-none"
          >
            {!widgetExpanded ? (
              <div className="bg-[#FFFCF5]/95 backdrop-blur-md border border-[#17130F]/10 rounded-full px-3 py-1.5 shadow-card flex flex-col gap-1">
                <div className="flex items-center gap-1.5">
                  <span className="w-2 h-2 rounded-full bg-[#FF8C00]" />
                  <BrainPalMascot mood={todayBrainState.mood} size={22} />
                  <span className="text-xs font-bold text-[#17130F]">{todayTotal}</span>
                  <span className="text-[10px] font-bold text-[#FF6B35]">{activeApp}</span>
                </div>
                {timerProgress !== null && (
                  <div className="h-1 w-full rounded-full bg-[#82766A]/20 overflow-hidden">
                    <div
                      className="h-full bg-[#FF8C00] transition-all duration-300"
                      style={{ width: `${timerProgress}%` }}
                    />
                  </div>
                )}
              </div>
            ) : (
              <div className="w-56 bg-white/95 backdrop-blur-md border border-[#17130F]/10 rounded-2xl p-3.5 shadow-soft space-y-2.5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-[#17130F] flex items-center gap-1.5">
                    <Shield className="w-3.5 h-3.5 text-[#FF8C00]" /> OPEN PAL
                  </span>
                  <button
                    onClick={(e) => {
                      e.stopPropagation();
                      setWidgetExpanded(false);
                    }}
                    className="text-xs text-[#82766A] px-1"
                  >
                    —
                  </button>
                </div>
                <div className="flex items-center justify-between text-[11px] bg-[#FFFCF5] p-2 rounded-xl">
                  <span className="font-medium text-[#17130F]">Reels: {igCount}</span>
                  <span className="text-[#FF8C00] font-semibold">
                    {isHardLocked ? "Locked" : effectiveIgBlocked ? "Blocked" : "Counting"}
                  </span>
                </div>
                <div className="flex items-center justify-between text-[11px] bg-[#FFFCF5] p-2 rounded-xl">
                  <span className="font-medium text-[#17130F]">Shorts: {ytCount}</span>
                  <span className="text-[#FF6B35] font-semibold">
                    {isHardLocked ? "Locked" : effectiveYtBlocked ? "Blocked" : "Counting"}
                  </span>
                </div>
              </div>
            )}
          </div>
        )}

        {/* Warm & Bright Block Shield Overlay */}
        {shieldPlatform && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            className="absolute inset-0 z-40 bg-[#FFFCF5]/95 backdrop-blur-md flex items-center justify-center p-6"
          >
            <div className="w-full bg-white rounded-3xl p-6 shadow-soft text-center space-y-3 border border-[#17130F]/5">
              <div className="w-12 h-12 mx-auto rounded-2xl bg-[#FF8C00]/12 flex items-center justify-center text-[#FF8C00]">
                <Shield className="w-6 h-6" />
              </div>
              <h4 className="text-lg font-bold text-[#17130F]">
                {shieldPlatform} {shieldPlatform === "Instagram" ? "Reels" : "Shorts"}{" "}
                {isHardLocked ? "Hard-Locked" : "Blocked"}
              </h4>
              <p className="text-xs text-[#82766A] leading-relaxed">
                {isHardLocked
                  ? "300-reel daily limit reached. Unblocking is disabled until midnight."
                  : "OPEN PAL protected your focus. Tap below to head back or allow briefly."}
              </p>
              <p className="text-[11px] font-semibold text-[#FF6B35]">
                {isHardLocked ? `Hard Lock Active • Protected ${blockedCount} times` : `Protected you ${blockedCount} times`}
              </p>
              <button
                onClick={() => {
                  setShieldPlatform(null);
                  setSimLog("Executed Back action from Shield");
                }}
                className="w-full py-3 rounded-xl bg-gradient-to-r from-[#FF8C00] to-[#FF6B35] text-white text-xs font-semibold shadow-warmGlow"
              >
                Leave {shieldPlatform === "Instagram" ? "Reels" : "Shorts"}
              </button>
              {!isHardLocked && (
                <button
                  onClick={() => {
                    setShieldPlatform(null);
                    setSimLog(`Snoozed ${shieldPlatform} shield for 5 minutes`);
                  }}
                  className="w-full py-2.5 rounded-xl bg-[#FFFCF5] text-[#17130F] text-xs font-medium border border-[#17130F]/10"
                >
                  Allow for 5 minutes
                </button>
              )}
            </div>
          </motion.div>
        )}
      </div>

      {/* Warm & Bright Interactive Simulator Deck */}
      <div className="w-full max-w-sm bg-white rounded-3xl p-6 shadow-soft border border-[#17130F]/5 space-y-5">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-[11px] font-semibold uppercase tracking-wider text-[#FF8C00]">
              Interactive Test Deck
            </p>
            <h3 className="text-lg font-bold text-[#17130F]">Simulate Screen Events</h3>
          </div>
          <SlidersHorizontal className="w-5 h-5 text-[#82766A]" />
        </div>

        <p className="text-xs text-[#82766A] leading-relaxed">
          Drag the floating pill inside the phone or tap it to expand. Trigger simulated Reels &amp;
          Shorts watches below to test the {thresholdSec}-second rule and block shield.
        </p>

        <div className="space-y-2.5">
          <button
            onClick={() => simulateWatch("IG", 3.6)}
            className="w-full p-3.5 rounded-2xl bg-[#FFFCF5] hover:bg-[#FFAE00]/12 border border-[#17130F]/5 flex items-center justify-between text-left transition-colors"
          >
            <div>
              <p className="text-xs font-semibold text-[#17130F]">Watch Instagram Reel (3.6s)</p>
              <p className="text-[11px] text-[#82766A]">Exceeds {thresholdSec}s threshold</p>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-[#FF8C00]/15 text-[#FF8C00] text-[11px] font-semibold">
              +1 Reel
            </span>
          </button>

          <button
            onClick={() => simulateWatch("IG", 1.2)}
            className="w-full p-3.5 rounded-2xl bg-[#FFFCF5] hover:bg-[#17130F]/5 border border-[#17130F]/5 flex items-center justify-between text-left transition-colors"
          >
            <div className="flex items-center gap-2.5">
              <FastForward className="w-4 h-4 text-[#82766A]" />
              <div>
                <p className="text-xs font-semibold text-[#17130F]">Fast Scroll Past (1.2s)</p>
                <p className="text-[11px] text-[#82766A]">Under {thresholdSec}s — resets timer</p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-[#17130F]/5 text-[#82766A] text-[11px] font-medium">
              Ignored
            </span>
          </button>

          <button
            onClick={() => simulateWatch("YT", 4.2)}
            className="w-full p-3.5 rounded-2xl bg-[#FFFCF5] hover:bg-[#FF6B35]/12 border border-[#17130F]/5 flex items-center justify-between text-left transition-colors"
          >
            <div>
              <p className="text-xs font-semibold text-[#17130F]">Watch YouTube Short (4.2s)</p>
              <p className="text-[11px] text-[#82766A]">Exceeds {thresholdSec}s threshold</p>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-[#FF6B35]/15 text-[#FF6B35] text-[11px] font-semibold">
              +1 Short
            </span>
          </button>

          <button
            onClick={() => triggerShield("Instagram")}
            className="w-full p-3.5 rounded-2xl bg-gradient-to-r from-[#FF8C00] to-[#FF6B35] text-white flex items-center justify-between text-left shadow-warmGlow hover:opacity-95 transition-opacity"
          >
            <div className="flex items-center gap-2.5">
              <Ban className="w-4 h-4" />
              <div>
                <p className="text-xs font-semibold">Preview Reels Block Shield</p>
                <p className="text-[11px] text-white/80">Triggers Overlay Shield</p>
              </div>
            </div>
            <span className="text-[11px] font-semibold bg-white/20 px-2.5 py-1 rounded-full">
              Block
            </span>
          </button>
        </div>

        {/* Quick Brain Pal Mood Presets */}
        <div className="pt-1 space-y-2">
          <p className="text-[10px] font-semibold uppercase tracking-wider text-[#82766A]">
            Test Brain Pal Mood Thresholds
          </p>
          <div className="grid grid-cols-2 gap-2">
            <button
              onClick={() => {
                setRange("Today");
                setIgCount(14);
                setYtCount(6);
                setIgBlocked(false);
                setYtBlocked(false);
                setSimLog("Mood: Happy (< 100 clips)");
              }}
              className="py-2 px-2 rounded-xl bg-[#FFD700]/20 hover:bg-[#FFD700]/30 text-[#17130F] text-[11px] font-semibold text-center transition-colors"
            >
              Happy (&lt;100)
            </button>
            <button
              onClick={() => {
                setRange("Today");
                setIgCount(95);
                setYtCount(45);
                setIgBlocked(false);
                setYtBlocked(false);
                setSimLog("Mood: A Bit Tired (140 clips)");
              }}
              className="py-2 px-2 rounded-xl bg-[#FFAE00]/20 hover:bg-[#FFAE00]/30 text-[#17130F] text-[11px] font-semibold text-center transition-colors"
            >
              Tired (140)
            </button>
            <button
              onClick={() => {
                setRange("Today");
                setIgCount(155);
                setYtCount(75);
                setIgBlocked(false);
                setYtBlocked(false);
                setSimLog("Mood: Exhausted (230 clips)");
              }}
              className="py-2 px-2 rounded-xl bg-[#FF6B35]/20 hover:bg-[#FF6B35]/30 text-[#17130F] text-[11px] font-semibold text-center transition-colors"
            >
              Exhausted (230)
            </button>
            <button
              onClick={() => {
                setRange("Today");
                setIgCount(205);
                setYtCount(95);
                setSimLog("Hard Lock Triggered (300 clips) — Blocking locked ON");
              }}
              className="py-2 px-2 rounded-xl bg-[#FF6B35] hover:bg-[#FF6B35]/90 text-white text-[11px] font-semibold text-center transition-colors"
            >
              Hard Lock (300)
            </button>
          </div>
        </div>

        <div className="p-3.5 rounded-2xl bg-[#FFFCF5] border border-[#17130F]/5">
          <p className="text-[10px] font-semibold uppercase tracking-wider text-[#82766A]">
            Live Accessibility Telemetry
          </p>
          <p className="text-xs font-mono text-[#17130F] mt-1">{simLog}</p>
        </div>
      </div>
    </div>
  );
}
