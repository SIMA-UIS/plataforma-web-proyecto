// Badge de semáforo científico para la clasificación de la ganancia de Hake.
// Primitivo puro en Tailwind, sin dependencias externas.

import type { HakeLevel } from "../../lib/hake";

interface SemaphoreProps {
  level: HakeLevel | null;
  className?: string;
}

const STYLES: Record<HakeLevel, { label: string; emoji: string; classes: string }> = {
  BAJA: { label: "Baja", emoji: "🔴", classes: "bg-red-100 text-red-800 ring-red-600/20" },
  MEDIA: { label: "Media", emoji: "🟡", classes: "bg-yellow-100 text-yellow-800 ring-yellow-600/20" },
  ALTA: { label: "Alta", emoji: "🟢", classes: "bg-green-100 text-green-800 ring-green-600/20" },
};

const Semaphore = ({ level, className = "" }: SemaphoreProps) => {
  if (level === null) {
    return (
      <span
        className={`inline-flex items-center gap-1 rounded-full bg-gray-100 px-3 py-1 text-sm font-medium text-gray-600 ring-1 ring-inset ring-gray-500/20 ${className}`}
      >
        ⚪ N/A
      </span>
    );
  }

  const style = STYLES[level];
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-sm font-semibold ring-1 ring-inset ${style.classes} ${className}`}
    >
      {style.emoji} Ganancia {style.label}
    </span>
  );
};

export default Semaphore;
