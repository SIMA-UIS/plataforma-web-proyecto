"use client";

// Notificación ligera de éxito/error en Tailwind, sin dependencias externas.
// El padre controla su visibilidad (montar/desmontar) y recibe onClose.

import { useEffect } from "react";
import { FaCheckCircle, FaTimesCircle, FaTimes } from "react-icons/fa";

export type ToastType = "success" | "error";

interface ToastProps {
  message: string;
  type?: ToastType;
  onClose: () => void;
  /** Milisegundos hasta el auto-cierre. 0 = no se cierra solo. */
  duration?: number;
}

const Toast = ({ message, type = "success", onClose, duration = 4000 }: ToastProps) => {
  useEffect(() => {
    if (duration <= 0) return;
    const timer = setTimeout(onClose, duration);
    return () => clearTimeout(timer);
  }, [duration, onClose]);

  const isSuccess = type === "success";

  return (
    <div
      role="status"
      aria-live="polite"
      className={`fixed bottom-6 right-6 z-50 flex max-w-sm items-start gap-3 rounded-lg px-4 py-3 shadow-lg ring-1 ring-inset ${
        isSuccess
          ? "bg-green-50 text-green-800 ring-green-600/20"
          : "bg-red-50 text-red-800 ring-red-600/20"
      }`}
    >
      <span className="mt-0.5 text-lg">
        {isSuccess ? <FaCheckCircle /> : <FaTimesCircle />}
      </span>
      <p className="text-sm font-medium">{message}</p>
      <button
        type="button"
        onClick={onClose}
        aria-label="Cerrar notificación"
        className="ml-2 opacity-70 transition hover:opacity-100"
      >
        <FaTimes />
      </button>
    </div>
  );
};

export default Toast;
