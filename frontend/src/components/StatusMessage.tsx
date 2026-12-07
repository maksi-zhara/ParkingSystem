import { AlertTriangle, CheckCircle2, Info } from "lucide-react";

interface StatusMessageProps {
  message?: string;
  tone?: "info" | "error" | "success";
}

export function StatusMessage({ message, tone = "info" }: StatusMessageProps) {
  if (!message) {
    return null;
  }

  const icon = tone === "error"
    ? <AlertTriangle size={22} />
    : tone === "success"
      ? <CheckCircle2 size={22} />
      : <Info size={22} />;
  const title = tone === "error" ? "Ошибка" : tone === "success" ? "Готово" : "Информация";

  return (
    <div className={`status-message status-message--${tone}`} role={tone === "error" ? "alert" : "status"}>
      <span className="status-message__icon">{icon}</span>
      <span className="status-message__content">
        <strong>{title}</strong>
        <span>{message}</span>
      </span>
    </div>
  );
}
