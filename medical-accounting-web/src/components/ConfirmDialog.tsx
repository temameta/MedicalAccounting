import { AlertTriangle, Loader2 } from 'lucide-react';
import { Modal } from './Modal';

interface ConfirmDialogProps {
  title: string;
  description: string;
  confirmLabel: string;
  pendingLabel: string;
  pending: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}

export function ConfirmDialog({
  title,
  description,
  confirmLabel,
  pendingLabel,
  pending,
  onCancel,
  onConfirm,
}: ConfirmDialogProps) {
  return (
    <Modal
      title={title}
      eyebrow="Подтверждение"
      onClose={onCancel}
      closeDisabled={pending}
      size="md"
      footer={(
        <>
          <button
            type="button"
            className="button button--ghost"
            onClick={onCancel}
            disabled={pending}
            data-autofocus
          >
            Отмена
          </button>
          <button
            type="button"
            className="button button--danger"
            onClick={onConfirm}
            disabled={pending}
          >
            {pending ? <Loader2 className="spin" size={18} /> : null}
            {pending ? pendingLabel : confirmLabel}
          </button>
        </>
      )}
    >
      <div className="confirm-content">
        <div className="confirm-icon">
          <AlertTriangle size={22} />
        </div>
        <p>{description}</p>
      </div>
    </Modal>
  );
}
