import { ChevronRight, Package, Pill } from 'lucide-react';
import { formatQuantity } from '../catalog';
import type { InventoryItem } from '../types';

interface MedicineListItemProps {
  item: InventoryItem;
  onClick: (item: InventoryItem) => void;
}

export function MedicineListItem({ item, onClick }: MedicineListItemProps) {
  const medication = item.medication;
  const isOutOfStock = item.quantity <= 0;

  return (
    <button
      type="button"
      className={`medicine-card ${isOutOfStock ? 'medicine-card--empty' : ''}`}
      onClick={() => onClick(item)}
      aria-label={`Открыть карточку ${medication.name}`}
    >
      <div className="medicine-card__body">
        <div className="medicine-card__title-row">
          <h3>{medication.name}</h3>
          {isOutOfStock && <span className="badge badge--danger">Закончилось</span>}
        </div>

        <p className="medicine-card__ingredients">
          {medication.activeIngredients.join(' · ')}
        </p>

        <div className="medicine-card__meta">
          <span className="meta-pill">
            <Pill size={14} />
            {medication.dosage}
          </span>
          <span className="meta-pill">
            <Package size={14} />
            {medication.formDisplayName} · {medication.packagingDisplayName}
          </span>
        </div>
      </div>

      <div className="medicine-card__stock">
        <span className="stock-number">{formatQuantity(item.quantity)}</span>
        <span className="stock-unit">{item.unitDisplayName}</span>
      </div>

      <ChevronRight className="medicine-card__chevron" size={20} />
    </button>
  );
}
