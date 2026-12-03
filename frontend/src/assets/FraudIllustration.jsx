export default function FraudIllustration() {
  return (
    <svg
      width="100%"
      viewBox="0 0 360 220"
      xmlns="http://www.w3.org/2000/svg"
      role="img"
      aria-label="Fraud detection dashboard illustration"
      style={{ display: 'block' }}
    >
      <defs>
        <linearGradient id="fi-card" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#ffffff" stopOpacity="0.16" />
          <stop offset="1" stopColor="#ffffff" stopOpacity="0.04" />
        </linearGradient>
        <linearGradient id="fi-bar" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#a5b4fc" />
          <stop offset="1" stopColor="#6366f1" />
        </linearGradient>
        <linearGradient id="fi-bar-alert" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#fda4af" />
          <stop offset="1" stopColor="#e11d48" />
        </linearGradient>
      </defs>

      <ellipse cx="180" cy="120" rx="150" ry="85" fill="#ffffff" opacity="0.05" />

      <rect
        x="20"
        y="30"
        width="320"
        height="160"
        rx="18"
        fill="url(#fi-card)"
        stroke="#ffffff"
        strokeOpacity="0.22"
      />

      <rect x="40" y="48" width="26" height="26" rx="8" fill="#ffffff" fillOpacity="0.18" />
      <path
        d="M48.5 59.5 l4.5 4.5 9-9.5"
        stroke="#ffffff"
        strokeWidth="2.4"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <rect x="78" y="54" width="64" height="6" rx="3" fill="#ffffff" fillOpacity="0.5" />
      <rect x="78" y="65" width="44" height="5" rx="2.5" fill="#ffffff" fillOpacity="0.3" />

      <g>
        <rect x="70" y="128" width="26" height="32" rx="4" fill="url(#fi-bar)" />
        <rect x="110" y="116" width="26" height="44" rx="4" fill="url(#fi-bar)" />
        <rect x="150" y="102" width="26" height="58" rx="4" fill="url(#fi-bar)" />
        <rect x="190" y="86" width="26" height="74" rx="4" fill="url(#fi-bar)" />
        <rect x="230" y="62" width="26" height="98" rx="4" fill="url(#fi-bar-alert)" />
        <line x1="40" y1="160" x2="320" y2="160" stroke="#ffffff" strokeOpacity="0.35" strokeWidth="1" />
        <line
          x1="40"
          y1="132"
          x2="320"
          y2="132"
          stroke="#a5b4fc"
          strokeOpacity="0.6"
          strokeWidth="1.5"
          strokeDasharray="6 6"
        />
      </g>

      <rect x="230" y="36" width="26" height="26" rx="8" fill="#e11d48" stroke="#ffffff" strokeWidth="2" />
      <text
        x="243"
        y="54"
        textAnchor="middle"
        fontSize="16"
        fontWeight="bold"
        fill="#ffffff"
        fontFamily="Arial, sans-serif"
      >
        !
      </text>
    </svg>
  );
}
