export const MEDICATION_FORMS = [
  'TABLET',
  'CAPSULE',
  'POWDER',
  'LIQUID',
  'SYRUP',
  'SUSPENSION',
  'SOLUTION',
  'DROPS',
  'SPRAY',
  'OINTMENT',
  'CREAM',
  'GEL',
  'SUPPOSITORY',
] as const;

export type MedicationForm = (typeof MEDICATION_FORMS)[number];

export const PACKAGING_OPTIONS = [
  'JAR',
  'SACHET',
  'BOTTLE',
  'BLISTER',
  'TUBE',
  'AMPOULE',
  'VIAL',
  'DROPPER_BOTTLE',
  'SPRAY_BOTTLE',
  'PACKAGE',
] as const;

export type Packaging = (typeof PACKAGING_OPTIONS)[number];

export type StockUnit = 'TABLET' | 'CAPSULE' | 'SACHET' | 'MILLILITER' | 'GRAM' | 'PIECE';

export interface Medication {
  id: string;
  name: string;
  activeIngredients: string[];
  dosage: string;
  form: MedicationForm;
  formDisplayName: string;
  packaging: Packaging;
  packagingDisplayName: string;
  stockUnit: StockUnit;
  stockUnitDisplayName: string;
  createdAt: string;
  updatedAt: string;
}

export interface InventoryItem {
  id: string;
  medication: Medication;
  quantity: number;
  unit: StockUnit;
  unitDisplayName: string;
  createdAt: string;
  updatedAt: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  hasNext: boolean;
  hasPrevious: boolean;
}

export interface CreateMedicationInput {
  name: string;
  activeIngredients: string[];
  dosage: string;
  form: MedicationForm;
  packaging: Packaging;
}

export interface CreateInventoryItemInput {
  medicationId: string;
  quantity: number;
}

export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
  errors?: Record<string, string>;
}
