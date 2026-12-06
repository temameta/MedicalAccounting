import { useEffect, useMemo, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ArrowDown,
  ArrowUp,
  HeartPulse,
  Plus,
  RefreshCw,
  RotateCcw,
  Search,
  SlidersHorizontal,
  X,
} from 'lucide-react';
import { Toaster, toast } from 'sonner';
import {
  decrementInventoryItem,
  deleteMedication,
  errorMessage,
  fetchInventory,
} from './api';
import {
  FORM_META,
  PACKAGING_LABELS,
  pluralize,
  searchText,
} from './catalog';
import { AddMedicationModal } from './components/AddMedicationModal';
import { MedicineListItem } from './components/MedicineListItem';
import { MedicationDetailsModal } from './components/MedicationDetailsModal';
import {
  PACKAGING_OPTIONS,
  type InventoryItem,
  type MedicationForm,
  type Packaging,
} from './types';

type AvailabilityFilter = 'all' | 'available' | 'empty';
type SortField = 'name' | 'quantity' | 'form' | 'packaging' | 'dosage' | 'activeIngredient';
type SortDirection = 'asc' | 'desc';
type QuantityMode = 'use' | 'finish';

interface QuantityChange {
  item: InventoryItem;
  amount: number;
  mode: QuantityMode;
}

const SORT_OPTIONS: Array<{ value: SortField; label: string }> = [
  { value: 'name', label: 'Название' },
  { value: 'quantity', label: 'Остаток' },
  { value: 'form', label: 'Форма' },
  { value: 'packaging', label: 'Упаковка' },
  { value: 'dosage', label: 'Дозировка' },
  { value: 'activeIngredient', label: 'Действующее вещество' },
];

const collator = new Intl.Collator('ru', {
  sensitivity: 'base',
  numeric: true,
});

function sortValue(item: InventoryItem, field: SortField): string | number {
  switch (field) {
    case 'name':
      return item.medication.name;
    case 'quantity':
      return item.quantity;
    case 'form':
      return item.medication.formDisplayName;
    case 'packaging':
      return item.medication.packagingDisplayName;
    case 'dosage':
      return item.medication.dosage;
    case 'activeIngredient':
      return item.medication.activeIngredients.join(' ');
  }
}

export default function App() {
  const queryClient = useQueryClient();
  const inventoryQuery = useQuery({
    queryKey: ['inventory'],
    queryFn: fetchInventory,
    staleTime: 10_000,
    retry: 1,
  });

  const [search, setSearch] = useState('');
  const [formFilter, setFormFilter] = useState<'all' | MedicationForm>('all');
  const [packagingFilter, setPackagingFilter] = useState<'all' | Packaging>('all');
  const [ingredientFilter, setIngredientFilter] = useState<string>('all');
  const [availabilityFilter, setAvailabilityFilter] = useState<AvailabilityFilter>('all');
  const [sortField, setSortField] = useState<SortField>('name');
  const [sortDirection, setSortDirection] = useState<SortDirection>('asc');
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [isAddOpen, setIsAddOpen] = useState(false);

  const items = useMemo(() => inventoryQuery.data ?? [], [inventoryQuery.data]);
  const selectedItem = useMemo(
    () => items.find((item) => item.id === selectedId) ?? null,
    [items, selectedId],
  );

  const availableCount = items.filter((item) => item.quantity > 0).length;
  const outOfStockCount = items.length - availableCount;

  const ingredientOptions = useMemo(() => {
    const values = new Set<string>();
    items.forEach((item) => {
      item.medication.activeIngredients.forEach((ingredient) => values.add(ingredient));
    });
    return Array.from(values).sort((a, b) => collator.compare(a, b));
  }, [items]);

  const packagingFilterOptions: readonly Packaging[] = formFilter === 'all'
    ? PACKAGING_OPTIONS
    : FORM_META[formFilter].packaging;

  useEffect(() => {
    if (formFilter !== 'all'
      && packagingFilter !== 'all'
      && !FORM_META[formFilter].packaging.includes(packagingFilter)) {
      setPackagingFilter('all');
    }
  }, [formFilter, packagingFilter]);

  useEffect(() => {
    if (ingredientFilter !== 'all' && !ingredientOptions.includes(ingredientFilter)) {
      setIngredientFilter('all');
    }
  }, [ingredientFilter, ingredientOptions]);

  useEffect(() => {
    if (selectedId && !selectedItem && !inventoryQuery.isFetching) {
      setSelectedId(null);
    }
  }, [inventoryQuery.isFetching, selectedId, selectedItem]);

  const quantityMutation = useMutation({
    mutationFn: ({ item, amount }: QuantityChange) => decrementInventoryItem(item.id, amount),
    onSuccess: (_updated, variables) => {
      queryClient.invalidateQueries({ queryKey: ['inventory'] });
      if (variables.mode === 'finish') {
        toast.success(`«${variables.item.medication.name}» отмечено как закончившееся`);
      } else {
        toast.success(
          `Списано: 1 ${variables.item.unitDisplayName} · «${variables.item.medication.name}»`,
        );
      }
    },
    onError: (error) => {
      toast.error(errorMessage(error, 'Не удалось изменить остаток'));
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (item: InventoryItem) => deleteMedication(item.medication.id),
    onSuccess: (_data, item) => {
      queryClient.invalidateQueries({ queryKey: ['inventory'] });
      setSelectedId(null);
      toast.success(`«${item.medication.name}» удалено из базы`);
    },
    onError: (error) => {
      toast.error(errorMessage(error, 'Не удалось удалить лекарство'));
    },
  });

  const filteredItems = useMemo(() => {
    const query = searchText(search);
    const ingredientQuery = searchText(ingredientFilter);
    const filtered = items.filter((item) => {
      const medication = item.medication;

      if (query) {
        const nameMatches = searchText(medication.name).includes(query);
        const ingredientMatches = medication.activeIngredients
          .some((ingredient) => searchText(ingredient).includes(query));
        if (!nameMatches && !ingredientMatches) {
          return false;
        }
      }

      if (formFilter !== 'all' && medication.form !== formFilter) {
        return false;
      }
      if (packagingFilter !== 'all' && medication.packaging !== packagingFilter) {
        return false;
      }
      if (ingredientFilter !== 'all'
        && !medication.activeIngredients
          .some((ingredient) => searchText(ingredient) === ingredientQuery)) {
        return false;
      }
      if (availabilityFilter === 'available' && item.quantity <= 0) {
        return false;
      }
      if (availabilityFilter === 'empty' && item.quantity > 0) {
        return false;
      }

      return true;
    });

    return filtered.sort((first, second) => {
      const firstValue = sortValue(first, sortField);
      const secondValue = sortValue(second, sortField);
      let result: number;

      if (typeof firstValue === 'number' && typeof secondValue === 'number') {
        result = firstValue - secondValue;
      } else {
        result = collator.compare(String(firstValue), String(secondValue));
      }

      if (result === 0 && sortField !== 'name') {
        result = collator.compare(first.medication.name, second.medication.name);
      }

      return sortDirection === 'asc' ? result : -result;
    });
  }, [
    availabilityFilter,
    formFilter,
    ingredientFilter,
    items,
    packagingFilter,
    search,
    sortDirection,
    sortField,
  ]);

  const hasFilters = Boolean(search)
    || formFilter !== 'all'
    || packagingFilter !== 'all'
    || ingredientFilter !== 'all'
    || availabilityFilter !== 'all';

  const selectedQuantityPending = Boolean(
    selectedItem
      && quantityMutation.isPending
      && quantityMutation.variables?.item.id === selectedItem.id,
  );

  function resetFilters() {
    setSearch('');
    setFormFilter('all');
    setPackagingFilter('all');
    setIngredientFilter('all');
    setAvailabilityFilter('all');
  }

  function handleUse(item: InventoryItem) {
    quantityMutation.mutate({ item, amount: 1, mode: 'use' });
  }

  function handleFinish(item: InventoryItem) {
    if (item.quantity > 0) {
      quantityMutation.mutate({ item, amount: item.quantity, mode: 'finish' });
    }
  }

  return (
    <div className="app">
      <header className="app-header">
        <div className="brand">
          <span className="brand__icon"><HeartPulse size={25} /></span>
          <div>
            <p className="eyebrow">Личный медицинский учёт</p>
            <h1>Домашняя аптечка</h1>
            <p className="brand__subtitle">
              Следите за остатками и составом без таблиц и стикеров.
            </p>
          </div>
        </div>

        <div className="header-stats" aria-label="Сводка по аптечке">
          <div className="header-stat">
            <strong>{items.length}</strong>
            <span>{pluralize(items.length, 'позиция', 'позиции', 'позиций')}</span>
          </div>
          <div className="header-stat header-stat--accent">
            <strong>{availableCount}</strong>
            <span>в наличии</span>
          </div>
          <div className="header-stat header-stat--muted">
            <strong>{outOfStockCount}</strong>
            <span>закончилось</span>
          </div>
        </div>
      </header>

      <main className="workspace">
        <aside className="sidebar">
          <div className="sidebar__heading">
            <div>
              <p className="eyebrow">Управление</p>
              <h2>Поиск и фильтры</h2>
            </div>
            {hasFilters && (
              <button type="button" className="text-button" onClick={resetFilters}>
                <RotateCcw size={14} />
                Сбросить
              </button>
            )}
          </div>

          <div className="search-field">
            <Search className="search-field__icon" size={19} />
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Название или компонент"
              aria-label="Поиск по названию или активному компоненту"
            />
            {search && (
              <button
                type="button"
                className="search-field__clear"
                onClick={() => setSearch('')}
                aria-label="Очистить поиск"
              >
                <X size={16} />
              </button>
            )}
          </div>

          <button
            type="button"
            className="add-button"
            onClick={() => setIsAddOpen(true)}
          >
            <Plus size={20} />
            Добавить лекарство
          </button>

          <section className="filter-panel" aria-labelledby="filters-title">
            <div className="filter-panel__title">
              <SlidersHorizontal size={17} />
              <h3 id="filters-title">Фильтры</h3>
            </div>

            <div className="filter-grid">
              <label className="compact-field">
                <span>Форма</span>
                <select
                  value={formFilter}
                  onChange={(event) => {
                    const value = event.target.value;
                    setFormFilter(value === 'all' ? 'all' : value as MedicationForm);
                  }}
                >
                  <option value="all">Все формы</option>
                  {(Object.keys(FORM_META) as MedicationForm[]).map((form) => (
                    <option key={form} value={form}>{FORM_META[form].label}</option>
                  ))}
                </select>
              </label>

              <label className="compact-field">
                <span>Упаковка</span>
                <select
                  value={packagingFilter}
                  onChange={(event) => {
                    const value = event.target.value;
                    setPackagingFilter(value === 'all' ? 'all' : value as Packaging);
                  }}
                >
                  <option value="all">Все упаковки</option>
                  {packagingFilterOptions.map((packaging) => (
                    <option key={packaging} value={packaging}>
                      {PACKAGING_LABELS[packaging]}
                    </option>
                  ))}
                </select>
              </label>

              <label className="compact-field compact-field--full">
                <span>Действующее вещество</span>
                <select
                  value={ingredientFilter}
                  onChange={(event) => setIngredientFilter(event.target.value)}
                >
                  <option value="all">Все компоненты</option>
                  {ingredientOptions.map((ingredient) => (
                    <option key={ingredient} value={ingredient}>{ingredient}</option>
                  ))}
                </select>
              </label>
            </div>

            <div className="availability">
              <span className="availability__label">Наличие</span>
              <div className="segmented" role="group" aria-label="Фильтр по наличию">
                {([
                  ['all', 'Все'],
                  ['available', 'В наличии'],
                  ['empty', 'Закончилось'],
                ] as Array<[AvailabilityFilter, string]>).map(([value, label]) => (
                  <button
                    key={value}
                    type="button"
                    className={availabilityFilter === value ? 'is-active' : ''}
                    onClick={() => setAvailabilityFilter(value)}
                    aria-pressed={availabilityFilter === value}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>
          </section>

          <section className="sort-panel" aria-labelledby="sort-title">
            <div className="filter-panel__title">
              <h3 id="sort-title">Сортировка</h3>
            </div>
            <div className="sort-row">
              <label className="compact-field">
                <span>Поле</span>
                <select
                  value={sortField}
                  onChange={(event) => setSortField(event.target.value as SortField)}
                >
                  {SORT_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>{option.label}</option>
                  ))}
                </select>
              </label>
              <button
                type="button"
                className="direction-button"
                onClick={() => setSortDirection((current) => current === 'asc' ? 'desc' : 'asc')}
                aria-label={sortDirection === 'asc'
                  ? 'По возрастанию. Переключить на убывание'
                  : 'По убыванию. Переключить на возрастание'}
                title={sortDirection === 'asc' ? 'По возрастанию' : 'По убыванию'}
              >
                {sortDirection === 'asc' ? <ArrowUp size={19} /> : <ArrowDown size={19} />}
              </button>
            </div>
            <p className="field-hint">
              Название и остаток сортируются в обе стороны; остальные поля — по алфавиту.
            </p>
          </section>

          <div className="sidebar__footer">
            <span className="result-count">
              Найдено: <strong>{filteredItems.length}</strong>
            </span>
            <span>
              {pluralize(filteredItems.length, 'позиция', 'позиции', 'позиций')}
            </span>
          </div>
        </aside>

        <section className="inventory-panel" aria-labelledby="inventory-title">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">Сейчас в аптечке</p>
              <h2 id="inventory-title">Лекарства</h2>
              <p className="panel-subtitle">
                Нажмите на карточку, чтобы открыть состав, остаток и действия.
              </p>
            </div>
            <button
              type="button"
              className="icon-button icon-button--surface"
              onClick={() => inventoryQuery.refetch()}
              disabled={inventoryQuery.isFetching}
              aria-label="Обновить список"
              title="Обновить список"
            >
              <RefreshCw className={inventoryQuery.isFetching ? 'spin' : ''} size={19} />
            </button>
          </div>

          {inventoryQuery.isPending && (
            <div className="medicine-grid" aria-label="Загрузка лекарств">
              {Array.from({ length: 6 }).map((_, index) => (
                <div key={index} className="medicine-card medicine-card--skeleton">
                  <div className="skeleton-line skeleton-line--title" />
                  <div className="skeleton-line skeleton-line--text" />
                  <div className="skeleton-line skeleton-line--meta" />
                </div>
              ))}
            </div>
          )}

          {inventoryQuery.isError && (
            <div className="empty-state empty-state--error">
              <div className="empty-state__icon"><RefreshCw size={24} /></div>
              <h3>Не удалось загрузить аптечку</h3>
              <p>{errorMessage(inventoryQuery.error, 'Проверьте подключение к серверу.')}</p>
              <button
                type="button"
                className="button button--primary"
                onClick={() => inventoryQuery.refetch()}
              >
                Попробовать снова
              </button>
            </div>
          )}

          {!inventoryQuery.isPending
            && !inventoryQuery.isError
            && items.length === 0
            && (
              <div className="empty-state">
                <div className="empty-state__icon"><HeartPulse size={26} /></div>
                <h3>Аптечка пока пуста</h3>
                <p>Добавьте первое лекарство, укажите форму, упаковку и начальный остаток.</p>
                <button
                  type="button"
                  className="button button--primary"
                  onClick={() => setIsAddOpen(true)}
                >
                  <Plus size={18} />
                  Добавить лекарство
                </button>
              </div>
            )}

          {!inventoryQuery.isPending
            && !inventoryQuery.isError
            && items.length > 0
            && filteredItems.length === 0
            && (
              <div className="empty-state">
                <div className="empty-state__icon"><Search size={25} /></div>
                <h3>Ничего не найдено</h3>
                <p>Попробуйте изменить запрос или сбросить фильтры.</p>
                <button
                  type="button"
                  className="button button--secondary"
                  onClick={resetFilters}
                >
                  <RotateCcw size={17} />
                  Сбросить фильтры
                </button>
              </div>
            )}

          {!inventoryQuery.isPending
            && !inventoryQuery.isError
            && filteredItems.length > 0
            && (
              <div className="medicine-grid" aria-live="polite">
                {filteredItems.map((item) => (
                  <MedicineListItem
                    key={item.id}
                    item={item}
                    onClick={(selected) => setSelectedId(selected.id)}
                  />
                ))}
              </div>
            )}
        </section>
      </main>

      {isAddOpen && <AddMedicationModal onClose={() => setIsAddOpen(false)} />}

      {selectedItem && (
        <MedicationDetailsModal
          item={selectedItem}
          quantityPending={selectedQuantityPending}
          deletePending={deleteMutation.isPending}
          onClose={() => setSelectedId(null)}
          onUse={handleUse}
          onFinish={handleFinish}
          onDelete={(item) => deleteMutation.mutate(item)}
        />
      )}

      <Toaster
        position="top-right"
        richColors
        closeButton
        toastOptions={{ duration: 3500 }}
      />
    </div>
  );
}
