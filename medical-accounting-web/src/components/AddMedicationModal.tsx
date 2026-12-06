import { useEffect, useMemo, useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { AlertCircle, Loader2, Plus } from 'lucide-react';
import { toast } from 'sonner';
import {
  addInventoryItem,
  ApiError,
  createMedication,
  deleteMedication,
  errorMessage,
} from '../api';
import {
  FORM_META,
  isDiscreteUnit,
  PACKAGING_LABELS,
  UNIT_LABELS,
  unitFor,
} from '../catalog';
import {
  MEDICATION_FORMS,
  type CreateMedicationInput,
  type MedicationForm,
  type Packaging,
} from '../types';
import { Modal } from './Modal';

interface AddMedicationModalProps {
  onClose: () => void;
}

interface FormState {
  name: string;
  ingredients: string;
  dosage: string;
  form: MedicationForm;
  packaging: Packaging;
  quantity: string;
}

interface AddVariables {
  medication: CreateMedicationInput;
  quantity: number;
}

const INITIAL_FORM: FormState = {
  name: '',
  ingredients: '',
  dosage: '',
  form: 'TABLET',
  packaging: FORM_META.TABLET.packaging[0],
  quantity: '1',
};

function parseIngredients(raw: string): string[] {
  const seen = new Set<string>();
  return raw
    .split(',')
    .map((value) => value.trim().replace(/\s+/g, ' '))
    .filter(Boolean)
    .filter((value) => {
      const key = value.toLocaleLowerCase('ru');
      if (seen.has(key)) {
        return false;
      }
      seen.add(key);
      return true;
    });
}

export function AddMedicationModal({ onClose }: AddMedicationModalProps) {
  const queryClient = useQueryClient();
  const [form, setForm] = useState<FormState>(INITIAL_FORM);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [serverError, setServerError] = useState<string | null>(null);
  const [serverFieldErrors, setServerFieldErrors] = useState<Record<string, string>>({});

  const packagingOptions = FORM_META[form.form].packaging;
  const unit = unitFor(form.form, form.packaging);
  const discrete = isDiscreteUnit(unit);
  const ingredientPreview = useMemo(
    () => parseIngredients(form.ingredients),
    [form.ingredients],
  );

  useEffect(() => {
    if (!packagingOptions.includes(form.packaging)) {
      setForm((current) => ({
        ...current,
        packaging: packagingOptions[0],
      }));
    }
  }, [form.packaging, packagingOptions]);

  const mutation = useMutation({
    mutationFn: async ({ medication, quantity }: AddVariables) => {
      const created = await createMedication(medication);
      try {
        await addInventoryItem({
          medicationId: created.id,
          quantity,
        });
      } catch (error) {
        // Do not leave a catalog entry without an inventory position behind.
        await deleteMedication(created.id).catch(() => undefined);
        throw error;
      }
      return created;
    },
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['inventory'] });
      toast.success(`«${created.name}» добавлено в аптечку`);
      onClose();
    },
    onError: (error) => {
      setServerError(errorMessage(error, 'Не удалось добавить лекарство'));
      if (error instanceof ApiError && error.problem?.errors) {
        setServerFieldErrors(error.problem.errors);
      }
    },
  });

  function updateField<K extends keyof FormState>(field: K, value: FormState[K]) {
    setForm((current) => ({ ...current, [field]: value }));
    setErrors((current) => {
      const next = { ...current };
      delete next[field];
      return next;
    });
    setServerError(null);
    setServerFieldErrors((current) => {
      const next = { ...current };
      delete next[field];
      return next;
    });
  }

  function handleFormChange(formValue: MedicationForm) {
    const nextPackaging = FORM_META[formValue].packaging;
    setForm((current) => ({
      ...current,
      form: formValue,
      packaging: nextPackaging.includes(current.packaging)
        ? current.packaging
        : nextPackaging[0],
    }));
    setErrors((current) => {
      const next = { ...current };
      delete next.form;
      delete next.packaging;
      return next;
    });
    setServerError(null);
  }

  function validate(): boolean {
    const nextErrors: Record<string, string> = {};
    const quantity = Number(form.quantity.replace(',', '.'));

    if (!form.name.trim()) {
      nextErrors.name = 'Укажите название лекарства';
    }
    if (ingredientPreview.length === 0) {
      nextErrors.ingredients = 'Укажите хотя бы один активный компонент';
    }
    if (!form.dosage.trim()) {
      nextErrors.dosage = 'Укажите дозировку';
    }
    if (!Number.isFinite(quantity) || quantity <= 0) {
      nextErrors.quantity = 'Количество должно быть больше нуля';
    } else if (discrete && !Number.isInteger(quantity)) {
      nextErrors.quantity = `Для единицы «${UNIT_LABELS[unit]}» нужно целое число`;
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setServerError(null);
    setServerFieldErrors({});

    if (!validate()) {
      return;
    }

    const quantity = Number(form.quantity.replace(',', '.'));
    mutation.mutate({
      medication: {
        name: form.name.trim(),
        activeIngredients: ingredientPreview,
        dosage: form.dosage.trim(),
        form: form.form,
        packaging: form.packaging,
      },
      quantity,
    });
  }

  const fieldError = (field: string) => errors[field] ?? serverFieldErrors[field];
  const ingredientsError = errors.ingredients ?? serverFieldErrors.activeIngredients;

  return (
    <Modal
      title="Добавить лекарство"
      eyebrow="Новая позиция в аптечке"
      onClose={onClose}
      closeDisabled={mutation.isPending}
      size="lg"
      footer={(
        <>
          <button
            type="button"
            className="button button--ghost"
            onClick={onClose}
            disabled={mutation.isPending}
          >
            Отмена
          </button>
          <button
            type="submit"
            form="add-medication-form"
            className="button button--primary"
            disabled={mutation.isPending}
          >
            {mutation.isPending
              ? <Loader2 className="spin" size={18} />
              : <Plus size={18} />}
            {mutation.isPending ? 'Добавляем…' : 'Добавить в аптечку'}
          </button>
        </>
      )}
    >
      <form
        id="add-medication-form"
        className="form-grid"
        onSubmit={handleSubmit}
        noValidate
      >
        {serverError && (
          <div className="form-alert" role="alert">
            <AlertCircle size={18} />
            <span>{serverError}</span>
          </div>
        )}

        <div className="form-field form-field--full">
          <label htmlFor="medication-name">Название</label>
          <input
            id="medication-name"
            value={form.name}
            onChange={(event) => updateField('name', event.target.value)}
            placeholder="Например, Парацетамол"
            maxLength={200}
            data-autofocus
            aria-invalid={Boolean(fieldError('name'))}
          />
          {fieldError('name') && <p className="field-error">{fieldError('name')}</p>}
        </div>

        <div className="form-field form-field--full">
          <label htmlFor="medication-ingredients">Активные компоненты</label>
          <input
            id="medication-ingredients"
            value={form.ingredients}
            onChange={(event) => updateField('ingredients', event.target.value)}
            placeholder="Парацетамол, кофеин"
            maxLength={600}
            aria-invalid={Boolean(ingredientsError)}
          />
          <p className="field-hint">
            Перечислите через запятую. По этим компонентам тоже работает поиск.
          </p>
          {ingredientPreview.length > 0 && (
            <div className="chip-row">
              {ingredientPreview.map((ingredient) => (
                <span key={ingredient} className="chip">{ingredient}</span>
              ))}
            </div>
          )}
          {ingredientsError && <p className="field-error">{ingredientsError}</p>}
        </div>

        <div className="form-field">
          <label htmlFor="medication-dosage">Дозировка</label>
          <input
            id="medication-dosage"
            value={form.dosage}
            onChange={(event) => updateField('dosage', event.target.value)}
            placeholder="500 мг"
            maxLength={100}
            aria-invalid={Boolean(fieldError('dosage'))}
          />
          {fieldError('dosage') && <p className="field-error">{fieldError('dosage')}</p>}
        </div>

        <div className="form-field">
          <label htmlFor="medication-form">Лекарственная форма</label>
          <select
            id="medication-form"
            value={form.form}
            onChange={(event) => handleFormChange(event.target.value as MedicationForm)}
          >
            {MEDICATION_FORMS.map((value) => (
              <option key={value} value={value}>
                {FORM_META[value].label}
              </option>
            ))}
          </select>
          {fieldError('form') && <p className="field-error">{fieldError('form')}</p>}
        </div>

        <div className="form-field">
          <label htmlFor="medication-packaging">Упаковка</label>
          <select
            id="medication-packaging"
            value={form.packaging}
            onChange={(event) => updateField('packaging', event.target.value as Packaging)}
            aria-invalid={Boolean(fieldError('packaging'))}
          >
            {packagingOptions.map((value) => (
              <option key={value} value={value}>
                {PACKAGING_LABELS[value]}
              </option>
            ))}
          </select>
          {fieldError('packaging') && <p className="field-error">{fieldError('packaging')}</p>}
        </div>

        <div className="form-field">
          <label htmlFor="medication-quantity">Начальный остаток</label>
          <div className="input-with-suffix">
            <input
              id="medication-quantity"
              type="number"
              inputMode="decimal"
              value={form.quantity}
              onChange={(event) => updateField('quantity', event.target.value)}
              step={discrete ? 1 : 0.001}
              min={discrete ? 1 : 0.001}
              aria-invalid={Boolean(fieldError('quantity'))}
            />
            <span>{UNIT_LABELS[unit]}</span>
          </div>
          <p className="field-hint">
            {discrete
              ? 'Целое количество единиц.'
              : 'Можно указать дробное количество, до трёх знаков после запятой.'}
          </p>
          {fieldError('quantity') && <p className="field-error">{fieldError('quantity')}</p>}
        </div>

        <div className="unit-preview form-field--full">
          <span className="unit-preview__label">Единица учёта остатка</span>
          <strong>{UNIT_LABELS[unit]}</strong>
          <span className="unit-preview__hint">
            определяется формой «{FORM_META[form.form].label.toLowerCase()}» и упаковкой
            {' '}
            «{PACKAGING_LABELS[form.packaging]}»
          </span>
        </div>
      </form>
    </Modal>
  );
}
