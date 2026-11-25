export type BrainMood = "happy" | "tired" | "exhausted";

export function getBrainMood(count: number): {
  mood: BrainMood;
  label: string;
  subtitle: string;
} {
  if (count < 100) {
    return {
      mood: "happy",
      label: "Happy",
      subtitle: "Under 100 today — Brain Pal is fresh",
    };
  }
  if (count <= 200) {
    return {
      mood: "tired",
      label: "A Bit Tired",
      subtitle: "100–200 seen — Brain Pal needs a breather",
    };
  }
  return {
    mood: "exhausted",
    label: "Exhausted",
    subtitle: "Over 200 seen — time to rest & block",
  };
}

export default function BrainPalMascot({
  mood,
  size = 64,
}: {
  mood: BrainMood;
  size?: number;
}) {
  const palette =
    mood === "happy"
      ? { top: "#FFD700", bottom: "#FFAE00", stroke: "#D98A00", glow: "#FFD700" }
      : mood === "tired"
      ? { top: "#FFB84C", bottom: "#FF8C00", stroke: "#B85C00", glow: "#FFAE00" }
      : { top: "#FF7A45", bottom: "#E84A27", stroke: "#992B11", glow: "#FF6B35" };

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 120 120"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-label={`Brain Pal feeling ${mood}`}
    >
      <defs>
        <linearGradient id={`brainGrad-${mood}`} x1="60" y1="22" x2="60" y2="96" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor={palette.top} />
          <stop offset="100%" stopColor={palette.bottom} />
        </linearGradient>
        <radialGradient id={`glow-${mood}`} cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor={palette.glow} stopOpacity="0.35" />
          <stop offset="100%" stopColor={palette.glow} stopOpacity="0" />
        </radialGradient>
      </defs>

      {/* Warm Soft Aura */}
      <circle cx="60" cy="60" r="54" fill={`url(#glow-${mood})`} />

      {/* Arms & Legs */}
      {mood === "happy" && (
        <g stroke="#5A2D14" strokeWidth="4.2" strokeLinecap="round">
          <path d="M27 64 Q14 52 12 41" />
          <path d="M93 64 Q106 52 108 41" />
          <path d="M49 90 L48 107" />
          <path d="M71 90 L72 107" />
        </g>
      )}
      {mood === "tired" && (
        <g stroke="#5A2D14" strokeWidth="4.2" strokeLinecap="round">
          <path d="M27 66 Q18 76 19 86" />
          <path d="M93 66 Q102 76 101 86" />
          <path d="M49 90 L49 107" />
          <path d="M71 90 L71 107" />
        </g>
      )}
      {mood === "exhausted" && (
        <g stroke="#5A2D14" strokeWidth="4.2" strokeLinecap="round">
          <path d="M26 74 Q14 86 11 94" />
          <path d="M94 74 Q106 86 109 94" />
          <path d="M46 92 Q36 102 33 106" />
          <path d="M74 92 Q84 102 87 106" />
        </g>
      )}

      {/* Brain Cloud Silhouette */}
      <g>
        <path
          d="M36 42 C32 29, 49 21, 60 27 C71 21, 88 29, 84 42 C96 45, 98 63, 90 71 C94 83, 80 94, 67 91 C63 95, 57 95, 53 91 C40 94, 26 83, 30 71 C22 63, 24 45, 36 42 Z"
          fill={`url(#brainGrad-${mood})`}
          stroke={palette.stroke}
          strokeWidth="3"
          strokeLinejoin="round"
        />
        {/* Brain Folds */}
        <path
          d="M60 28 C57 35, 62 39, 59 44 M42 40 C47 42, 49 46, 46 50 M78 40 C73 42, 71 46, 74 50"
          stroke={palette.stroke}
          strokeOpacity="0.55"
          strokeWidth="2.4"
          strokeLinecap="round"
        />
      </g>

      {/* Rosy Cheeks */}
      <ellipse cx="39" cy="67" rx="5.5" ry="3.2" fill="#FF6B5A" fillOpacity="0.55" />
      <ellipse cx="81" cy="67" rx="5.5" ry="3.2" fill="#FF6B5A" fillOpacity="0.55" />

      {/* Expressions & Accents */}
      {mood === "happy" && (
        <>
          <path d="M41 58 Q46 50 51 58" stroke="#4A2511" strokeWidth="3.2" strokeLinecap="round" />
          <path d="M69 58 Q74 50 79 58" stroke="#4A2511" strokeWidth="3.2" strokeLinecap="round" />
          <path d="M50 67 H70 Q60 81 50 67 Z" fill="#4A2511" />
          <path d="M55 73 Q60 76 65 73" stroke="#FF7A6B" strokeWidth="2.4" strokeLinecap="round" />
          {/* Sparkles */}
          <path d="M18 22 L20 27 L25 29 L20 31 L18 36 L16 31 L11 29 L16 27 Z" fill="#FFD700" />
          <circle cx="98" cy="24" r="2.6" fill="#FFD700" />
        </>
      )}

      {mood === "tired" && (
        <>
          {/* Half-closed tired eyes */}
          <circle cx="46" cy="58" r="5.5" fill="#FFFFFF" />
          <circle cx="74" cy="58" r="5.5" fill="#FFFFFF" />
          <circle cx="46" cy="59" r="2.6" fill="#4A2511" />
          <circle cx="74" cy="59" r="2.6" fill="#4A2511" />
          <path d="M40 55 H52" stroke="#4A2511" strokeWidth="3" strokeLinecap="round" />
          <path d="M68 55 H80" stroke="#4A2511" strokeWidth="3" strokeLinecap="round" />
          <path d="M41 48 L51 50" stroke="#4A2511" strokeWidth="2.4" strokeLinecap="round" />
          <path d="M79 48 L69 50" stroke="#4A2511" strokeWidth="2.4" strokeLinecap="round" />
          {/* Wavy mouth */}
          <path
            d="M50 71 Q55 67 60 71 Q65 75 70 71"
            stroke="#4A2511"
            strokeWidth="3"
            strokeLinecap="round"
          />
          {/* Sweat Drop */}
          <path
            d="M89 35 C93 41, 95 45, 92 49 C89 51, 86 50, 86 46 C86 43, 87 39, 89 35 Z"
            fill="#FFE066"
            stroke="#D98A00"
            strokeWidth="1.8"
          />
        </>
      )}

      {mood === "exhausted" && (
        <>
          {/* X X eyes */}
          <path d="M41 53 L51 63 M51 53 L41 63" stroke="#4A2511" strokeWidth="3.2" strokeLinecap="round" />
          <path d="M69 53 L79 63 M79 53 L69 63" stroke="#4A2511" strokeWidth="3.2" strokeLinecap="round" />
          {/* Tired open mouth */}
          <ellipse cx="60" cy="73" rx="6.5" ry="4.5" fill="#4A2511" />
          {/* Zzz */}
          <text x="84" y="25" fill="#FF8C00" fontSize="11" fontWeight="bold">
            z
          </text>
          <text x="93" y="19" fill="#FFAE00" fontSize="13" fontWeight="bold">
            Z
          </text>
          {/* Dizzy swirl */}
          <path
            d="M19 32 C23 28, 28 33, 24 37 C20 39, 17 35, 20 32"
            stroke="#FFB84C"
            strokeWidth="2.2"
            strokeLinecap="round"
          />
        </>
      )}
    </svg>
  );
}
