import { useState } from 'react';
import {
  Ban,
  CalendarClock,
  Loader2,
  Minus,
  Package,
  Pill,
  Trash2,
} from 'lucide-react';
import {
  formatDate,
  formatQuantity,
  PACKAGING_LABELS,
} from '../catalog';
import type { InventoryItem } from '../types';
import { Modal } from './Modal';
import { ConfirmDialog } from './ConfirmDialog';

interface MedicationDetailsModalProps {
  item: InventoryItem;
  quantityPending: boolean;
  deletePending: boolean;
  onClose: () => void;
  onUse: (item: InventoryItem) => void;
  onFinish: (item: InventoryItem) => void;
  onDelete: (item: InventoryItem) => void;
}

export function MedicationDetailsModal({
  item,
  quantityPending,
  deletePending,
  onClose,
  onUse,
  onFinish,
  onDelete,
}: MedicationDetailsModalProps) {
  const [confirmDelete, setConfirmDelete] = useState(false);
  const medication = item.medication;
  const isOutOfStock = item.quantity <= 0;
  const canUseOne = item.quantity >= 1;
  const canFinish = item.quantity > 0;

  return (
    <>
      <Modal
        title={medication.name}
        eyebrow="Карточка лекарства"
        onClose={onClose}
        closeDisabled={deletePending}
        closeOnEscape={!confirmDelete}
        trapFocus={!confirmDelete}
        size="lg"
        footer={(
          <div className="details-actions">
            <button
              type="button"
              className="button button--primary"
              onClick={() => onUse(item)}
              disabled={!canUseOne || quantityPending}
              title={canUseOne ? undefined : 'Осталось меньше одной единицы'}
            >
              {quantityPending ? <Loader2 className="spin" size={18} /> : <Minus size={18} />}
              Использовать
            </button>
            <button
              type="button"
              className="button button--secondary"
              onClick={() => onFinish(item)}
              disabled={!canFinish || quantityPending}
            >
              <Ban size={18} />
              Закончилось
            </button>
            <button
              type="button"
              className="button button--danger-ghost"
              onClick={() => setConfirmDelete(true)}
              disabled={deletePending}
            >
              <Trash2 size={18} />
              Удалить
            </button>
          </div>
        )}
      >
        <div className="details">
          <div className={`stock-hero ${isOutOfStock ? 'stock-hero--empty' : ''}`}>
            <div>
              <span className="stock-hero__label">Остаток</span>
              <div className="stock-hero__value">
                {formatQuantity(item.quantity)}
                <span>{item.unitDisplayName}</span>
              </div>
            </div>
            <div className="stock-hero__side">
              {isOutOfStock ? (
                <span className="badge badge--danger">Закончилось</span>
              ) : (
                <span className="badge badge--success">В наличии</span>
              )}
              <span className="stock-hero__unit">
                единица учёта: {item.unitDisplayName}
              </span>
            </div>
          </div>

          <div className="details-grid">
            <div className="detail-row">
              <span className="detail-label">Дозировка</span>
              <span className="detail-value">{medication.dosage}</span>
            </div>
            <div className="detail-row">
              <span className="detail-label">Форма выпуска</span>
              <span className="detail-value detail-value--with-icon">
                <Pill size={16} />
                {medication.formDisplayName}
              </span>
            </div>
            <div className="detail-row">
              <span className="detail-label">Упаковка</span>
              <span className="detail-value detail-value--with-icon">
                <Package size={16} />
                {PACKAGING_LABELS[medication.packaging] ?? medication.packagingDisplayName}
              </span>
            </div>
            <div className="detail-row">
              <span className="detail-label">Единица остатка</span>
              <span className="detail-value">{item.unitDisplayName}</span>
            </div>
          </div>

          <div className="details-section">
            <h3>Активные компоненты</h3>
            <div className="chip-row">
              {medication.activeIngredients.map((ingredient) => (
                <span key={ingredient} className="chip">{ingredient}</span>
              ))}
            </div>
          </div>

          <div className="details-dates">
            <CalendarClock size={16} />
            <span>Добавлено: {formatDate(item.createdAt)}</span>
            <span>Обновлено: {formatDate(item.updatedAt)}</span>
          </div>
        </div>
      </Modal>

      {confirmDelete && (
        <ConfirmDialog
          title="Удалить лекарство?"
          description={`«${medication.name}» будет удалено из базы вместе со всеми позициями в аптечке. Это действие нельзя отменить.`}
          confirmLabel="Удалить"
          pendingLabel="Удаляем…"
          pending={deletePending}
          onCancel={() => setConfirmDelete(false)}
          onConfirm={() => onDelete(item)}
        />
      )}
    </>
  );
}
