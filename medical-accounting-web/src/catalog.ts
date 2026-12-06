import type {
  MedicationForm,
  Packaging,
  StockUnit,
} from './types';

interface FormMeta {
  label: string;
  packaging: Packaging[];
}

export const FORM_META: Record<MedicationForm, FormMeta> = {
  TABLET: {
    label: 'Таблетки',
    packaging: ['BLISTER', 'JAR', 'BOTTLE', 'PACKAGE'],
  },
  CAPSULE: {
    label: 'Капсулы',
    packaging: ['BLISTER', 'JAR', 'BOTTLE', 'PACKAGE'],
  },
  POWDER: {
    label: 'Порошок',
    packaging: ['JAR', 'SACHET', 'BOTTLE'],
  },
  LIQUID: {
    label: 'Жидкость',
    packaging: ['BOTTLE', 'AMPOULE', 'VIAL', 'SACHET', 'DROPPER_BOTTLE'],
  },
  SYRUP: {
    label: 'Сироп',
    packaging: ['BOTTLE', 'VIAL'],
  },
  SUSPENSION: {
    label: 'Суспензия',
    packaging: ['BOTTLE', 'VIAL', 'AMPOULE'],
  },
  SOLUTION: {
    label: 'Раствор',
    packaging: ['BOTTLE', 'AMPOULE', 'VIAL', 'DROPPER_BOTTLE', 'SACHET'],
  },
  DROPS: {
    label: 'Капли',
    packaging: ['DROPPER_BOTTLE', 'VIAL', 'AMPOULE'],
  },
  SPRAY: {
    label: 'Спрей',
    packaging: ['SPRAY_BOTTLE', 'BOTTLE'],
  },
  OINTMENT: {
    label: 'Мазь',
    packaging: ['TUBE', 'JAR'],
  },
  CREAM: {
    label: 'Крем',
    packaging: ['TUBE', 'JAR'],
  },
  GEL: {
    label: 'Гель',
    packaging: ['TUBE', 'JAR'],
  },
  SUPPOSITORY: {
    label: 'Суппозитории',
    packaging: ['BLISTER', 'PACKAGE'],
  },
};

export const PACKAGING_LABELS: Record<Packaging, string> = {
  JAR: 'баночка',
  SACHET: 'пакетик',
  BOTTLE: 'флакон',
  BLISTER: 'блистер',
  TUBE: 'туба',
  AMPOULE: 'ампула',
  VIAL: 'флакон для инъекций',
  DROPPER_BOTTLE: 'флакон-капельница',
  SPRAY_BOTTLE: 'флакон со спрей-насадкой',
  PACKAGE: 'упаковка',
};

export const UNIT_LABELS: Record<StockUnit, string> = {
  TABLET: 'таблетка',
  CAPSULE: 'капсула',
  SACHET: 'пакетик',
  MILLILITER: 'мл',
  GRAM: 'г',
  PIECE: 'шт.',
};

const DISCRETE_UNITS: ReadonlySet<StockUnit> = new Set([
  'TABLET',
  'CAPSULE',
  'SACHET',
  'PIECE',
]);

export function unitFor(form: MedicationForm, packaging: Packaging): StockUnit {
  switch (form) {
    case 'TABLET':
      return 'TABLET';
    case 'CAPSULE':
      return 'CAPSULE';
    case 'SUPPOSITORY':
      return 'PIECE';
    case 'POWDER':
      return packaging === 'SACHET' ? 'SACHET' : 'GRAM';
    case 'LIQUID':
    case 'SYRUP':
    case 'SUSPENSION':
    case 'SOLUTION':
    case 'DROPS':
    case 'SPRAY':
      return 'MILLILITER';
    case 'OINTMENT':
    case 'CREAM':
    case 'GEL':
      return 'GRAM';
  }
}

export function isDiscreteUnit(unit: StockUnit): boolean {
  return DISCRETE_UNITS.has(unit);
}

const quantityFormatter = new Intl.NumberFormat('ru-RU', {
  maximumFractionDigits: 3,
});

const dateFormatter = new Intl.DateTimeFormat('ru-RU', {
  dateStyle: 'medium',
  timeStyle: 'short',
});

export function formatQuantity(value: number): string {
  return quantityFormatter.format(value);
}

export function formatDate(value: string): string {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '—' : dateFormatter.format(date);
}

export function formatIngredientList(ingredients: string[]): string {
  return ingredients.join(' · ');
}

export function pluralize(count: number, one: string, few: string, many: string): string {
  const absolute = Math.abs(count) % 100;
  const lastDigit = absolute % 10;

  if (absolute > 10 && absolute < 20) {
    return many;
  }
  if (lastDigit === 1) {
    return one;
  }
  if (lastDigit >= 2 && lastDigit <= 4) {
    return few;
  }
  return many;
}

export function searchText(value: string): string {
  return value.trim().toLocaleLowerCase('ru');
}
