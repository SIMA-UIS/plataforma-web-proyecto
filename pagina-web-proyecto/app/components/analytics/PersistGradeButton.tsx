"use client";

// Botón transaccional que persiste la calificación oficial invocando el servicio
// applyLearningGain. Gestiona el estado de carga (deshabilita el botón para
// evitar doble envío) y confirma el resultado mediante Toast.

import { useState } from "react";
import { FaSave, FaSpinner } from "react-icons/fa";
import { applyLearningGain, isCodeRedUnavailable } from "../../api/analytics.service";
import type { Grade } from "../../types/analytics";
import Toast from "../ui/Toast";
import type { ToastType } from "../ui/Toast";

interface PersistGradeButtonProps {
  studentId: string;
  courseId: string;
  onPersisted?: (grade: Grade) => void;
}

const PersistGradeButton = ({ studentId, courseId, onPersisted }: PersistGradeButtonProps) => {
  const [loading, setLoading] = useState(false);
  const [toast, setToast] = useState<{ message: string; type: ToastType } | null>(null);

  const handleClick = async () => {
    if (loading) return;
    setLoading(true);
    try {
      const grade = await applyLearningGain(studentId, courseId);
      if (grade == null) {
        setToast({
          message: "No hay simulación registrada para persistir la nota.",
          type: "error",
        });
      } else {
        const nota = grade.actividadExperiencial?.grade ?? "—";
        setToast({
          message: `Calificación persistida correctamente (nota: ${nota}).`,
          type: "success",
        });
        onPersisted?.(grade);
      }
    } catch (error) {
      setToast({
        message: isCodeRedUnavailable(error)
          ? "El motor XR (Code Red) no está disponible. Intenta más tarde."
          : "Ocurrió un error al persistir la calificación.",
        type: "error",
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      <button
        type="button"
        onClick={handleClick}
        disabled={loading}
        className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {loading ? <FaSpinner className="animate-spin" /> : <FaSave />}
        {loading ? "Persistiendo…" : "Aplicar y persistir calificación"}
      </button>

      {toast && (
        <Toast message={toast.message} type={toast.type} onClose={() => setToast(null)} />
      )}
    </>
  );
};

export default PersistGradeButton;
