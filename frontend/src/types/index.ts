export type Role = 'CUSTOMER' | 'SERVICE_ADVISOR' | 'MECHANIC' | 'ADMIN';

export type VehicleType = 'CAR' | 'MOTORCYCLE' | 'SCOOTER' | 'SUV' | 'COMMERCIAL_VEHICLE' | 'OTHER';
export type FuelType = 'PETROL' | 'DIESEL' | 'ELECTRIC' | 'HYBRID' | 'CNG';
export type TransmissionType = 'MANUAL' | 'AUTOMATIC' | 'AMT' | 'CVT' | 'DCT' | 'SINGLE_SPEED';

export type AppointmentStatus = 'PENDING' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED' | 'CHECKED_IN' | 'NO_SHOW';

export type ServiceRequestStatus =
  | 'CREATED'
  | 'INSPECTION_IN_PROGRESS'
  | 'ESTIMATE_PENDING'
  | 'AWAITING_CUSTOMER_APPROVAL'
  | 'APPROVED'
  | 'ASSIGNED'
  | 'IN_PROGRESS'
  | 'WAITING_FOR_PARTS'
  | 'SERVICE_COMPLETED'
  | 'QUALITY_CHECK'
  | 'READY_FOR_DELIVERY'
  | 'DELIVERED'
  | 'CANCELLED';

export type ApprovalStatus = 'NOT_REQUIRED' | 'PENDING' | 'APPROVED' | 'REJECTED';
export type EstimateStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUPERSEDED';
export type EstimateItemType = 'LABOR' | 'PART' | 'ADDITIONAL';
export type PaymentStatus = 'UNPAID' | 'PARTIALLY_PAID' | 'PAID' | 'REFUNDED';
export type PaymentMethod = 'CASH' | 'UPI' | 'CARD' | 'BANK_TRANSFER';
export type ReminderStatus = 'UPCOMING' | 'DUE' | 'OVERDUE' | 'COMPLETED' | 'DISMISSED';

export type MechanicSpecialization =
  | 'GENERAL_MAINTENANCE'
  | 'ENGINE_REPAIR'
  | 'ELECTRICAL_SYSTEMS'
  | 'BRAKE_SYSTEMS'
  | 'TRANSMISSION'
  | 'AC_SYSTEMS'
  | 'EV_MAINTENANCE';

export type PartCategory =
  | 'ENGINE_PARTS'
  | 'BRAKE_COMPONENTS'
  | 'FILTERS'
  | 'LUBRICANTS'
  | 'BATTERIES'
  | 'ELECTRICAL_COMPONENTS'
  | 'TIRES'
  | 'TRANSMISSION_PARTS'
  | 'AC_COMPONENTS'
  | 'ACCESSORIES';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: Record<string, string>;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface MechanicSummary {
  id: number;
  employeeId: string;
  specialization: MechanicSpecialization;
  experienceYears: number;
  available: boolean;
  maxActiveJobs: number;
}

export interface User {
  id: number;
  fullName: string;
  email: string;
  mobileNumber: string;
  role: Role;
  active: boolean;
  address?: string;
  createdAt: string;
  mechanicProfile?: MechanicSummary | null;
}

export interface AuthResponse {
  accessToken: string;
  expiresInMs: number;
  user: User;
}

export interface Vehicle {
  id: number;
  ownerId: number;
  ownerName: string;
  ownerEmail: string;
  registrationNumber: string;
  vehicleType: VehicleType;
  manufacturer: string;
  model: string;
  manufacturingYear: number;
  fuelType: FuelType;
  transmissionType: TransmissionType;
  color: string;
  odometerReading: number;
  vin?: string;
  lastServiceDate?: string;
  imageUrl?: string;
  archived: boolean;
  createdAt: string;
}

export interface ServiceType {
  id: number;
  name: string;
  description?: string;
  estimatedDurationMinutes: number;
  basePrice: number;
  defaultIntervalDays: number;
  defaultIntervalKm: number;
  taxRate?: number;
  recommendedSpecialization?: MechanicSpecialization;
  active: boolean;
}

export interface AvailableSlot {
  id: number;
  slotDate: string;
  startTime: string;
  endTime: string;
  maxCapacity: number;
  bookedCount: number;
  remainingCapacity: number;
  available: boolean;
}

export interface Appointment {
  id: number;
  bookingReference: string;
  customerId: number;
  customerName: string;
  customerEmail: string;
  customerMobile: string;
  vehicleId: number;
  vehicleRegistration: string;
  vehicleLabel: string;
  serviceTypeId: number;
  serviceTypeName: string;
  serviceBasePrice: number;
  appointmentDate: string;
  startTime: string;
  endTime: string;
  status: AppointmentStatus;
  issueDescription?: string;
  additionalRequirements?: string;
  advisorRemarks?: string;
  rejectionReason?: string;
  checkedInAt?: string;
  checkInMileage?: number;
  vehicleCondition?: string;
  serviceRequestId?: number;
  createdAt: string;
}

export interface ServiceTask {
  id: number;
  title: string;
  description?: string;
  mandatory: boolean;
  completed: boolean;
  completedByName?: string;
  completedAt?: string;
  notes?: string;
  sortOrder: number;
}

export interface ServiceRequest {
  id: number;
  requestNumber: string;
  appointmentId?: number;
  bookingReference?: string;
  customerId: number;
  customerName: string;
  customerEmail: string;
  customerMobile: string;
  vehicleId: number;
  vehicleRegistration: string;
  vehicleLabel: string;
  vehicleType: VehicleType;
  serviceTypeId: number;
  serviceTypeName: string;
  recommendedSpecialization?: MechanicSpecialization;
  advisorId?: number;
  advisorName?: string;
  mechanicId?: number;
  mechanicName?: string;
  status: ServiceRequestStatus;
  priority: 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';
  currentMileage: number;
  customerComplaints?: string;
  inspectionFindings?: string;
  estimatedCompletionTime?: string;
  estimatedLaborCharges: number;
  estimatedPartsCharges: number;
  estimatedTotalCost: number;
  approvalStatus: ApprovalStatus;
  actualStartTime?: string;
  actualCompletionTime?: string;
  deliveredAt?: string;
  qualityCheckPassed?: boolean;
  qualityCheckNotes?: string;
  finalServiceNotes?: string;
  technicalFindings?: string;
  nextServiceDate?: string;
  nextServiceOdometer?: number;
  invoiceId?: number;
  invoicePaymentStatus?: PaymentStatus;
  hasFeedback: boolean;
  tasks: ServiceTask[];
  createdAt: string;
  updatedAt: string;
}

export interface StatusHistory {
  id: number;
  previousStatus?: ServiceRequestStatus;
  newStatus: ServiceRequestStatus;
  updatedByName: string;
  updatedByRole: string;
  remarks?: string;
  createdAt: string;
}

export interface JobCard {
  id: number;
  jobCardNumber: string;
  serviceRequestId: number;
  requestNumber: string;
  customerName: string;
  vehicleRegistration: string;
  vehicleLabel: string;
  mechanicName?: string;
  approvalStatus: ApprovalStatus;
  serviceStatus: ServiceRequestStatus;
  estimatedTotalCost: number;
  requiredRepairs?: string;
  requiredPartsNotes?: string;
  checklistSummary?: string;
  vehicleConditionNotes?: string;
  qrPayload: string;
  qrCodeDataUrl: string;
  tasks: ServiceTask[];
  createdAt: string;
}

export interface EstimateItem {
  id?: number;
  itemType: EstimateItemType;
  description: string;
  quantity: number;
  unitPrice: number;
  taxRate?: number;
  lineTotal?: number;
}

export interface Estimate {
  id: number;
  serviceRequestId: number;
  requestNumber: string;
  revisionNumber: number;
  status: EstimateStatus;
  laborTotal: number;
  partsTotal: number;
  additionalCharges: number;
  discountAmount: number;
  taxAmount: number;
  grandTotal: number;
  notes?: string;
  customerRemarks?: string;
  createdByName: string;
  decidedByName?: string;
  decidedAt?: string;
  items: EstimateItem[];
  createdAt: string;
}

export interface Mechanic {
  id: number;
  userId: number;
  fullName: string;
  email: string;
  mobileNumber: string;
  employeeId: string;
  specialization: MechanicSpecialization;
  experienceYears: number;
  available: boolean;
  userActive: boolean;
  maxActiveJobs: number;
  activeJobCount: number;
  recommended: boolean;
  recommendationReason: string;
}

export interface SparePart {
  id: number;
  sku: string;
  name: string;
  category: PartCategory;
  manufacturer?: string;
  supplierId?: number;
  supplierName?: string;
  compatibleVehicleTypes?: string;
  purchasePrice: number;
  sellingPrice: number;
  taxRate?: number;
  availableQuantity: number;
  reservedQuantity: number;
  unreservedQuantity: number;
  reorderLevel: number;
  storageLocation?: string;
  lowStock: boolean;
  outOfStock: boolean;
  active: boolean;
  updatedAt: string;
}

export interface PartsUsage {
  id: number;
  serviceRequestId: number;
  sparePartId: number;
  sku: string;
  partName: string;
  status: 'RESERVED' | 'ISSUED' | 'RETURNED' | 'PARTIALLY_RETURNED';
  quantity: number;
  returnedQuantity: number;
  netQuantity: number;
  unitPriceSnapshot: number;
  taxRateSnapshot: number;
  lineTotal: number;
  requestedByName: string;
  remarks?: string;
  createdAt: string;
}

export interface InventoryTransaction {
  id: number;
  sparePartId: number;
  sku: string;
  partName: string;
  serviceRequestId?: number;
  serviceRequestNumber?: string;
  transactionType: string;
  quantityDelta: number;
  previousAvailable: number;
  newAvailable: number;
  previousReserved: number;
  newReserved: number;
  unitPrice?: number;
  performedByName: string;
  notes?: string;
  createdAt: string;
}

export interface InvoiceItem {
  id: number;
  itemType: string;
  description: string;
  quantity: number;
  unitPrice: number;
  taxRate: number;
  taxAmount: number;
  lineTotal: number;
}

export interface Invoice {
  id: number;
  invoiceNumber: string;
  serviceRequestId: number;
  requestNumber: string;
  customerId: number;
  customerName: string;
  customerEmail: string;
  customerMobile: string;
  vehicleId: number;
  vehicleRegistration: string;
  vehicleLabel: string;
  invoiceDate: string;
  finalized: boolean;
  laborCharges: number;
  partsCharges: number;
  additionalCharges: number;
  discountAmount: number;
  subtotal: number;
  taxAmount: number;
  grandTotal: number;
  amountPaid: number;
  outstandingAmount: number;
  paymentStatus: PaymentStatus;
  notes?: string;
  serviceCenterName: string;
  serviceCenterAddress: string;
  serviceCenterPhone: string;
  serviceCenterTaxId?: string;
  items: InvoiceItem[];
  createdAt: string;
}

export interface Payment {
  id: number;
  paymentReference: string;
  invoiceId: number;
  invoiceNumber: string;
  amount: number;
  paymentMethod: PaymentMethod;
  status: string;
  simulated: boolean;
  transactionNote?: string;
  recordedByName: string;
  paidAt: string;
}

export interface ServiceHistoryEntry {
  serviceRequestId: number;
  requestNumber: string;
  serviceTypeName: string;
  status: ServiceRequestStatus;
  odometerReading: number;
  mechanicName: string;
  finalServiceNotes?: string;
  serviceDate: string;
  nextServiceDate?: string;
  nextServiceOdometer?: number;
  totalCost: number;
  invoiceId?: number;
  invoiceNumber?: string;
  paymentStatus?: PaymentStatus;
  partsReplaced: string[];
}

export interface Reminder {
  id: number;
  vehicleId: number;
  vehicleRegistration: string;
  vehicleLabel: string;
  customerId: number;
  customerName: string;
  serviceTypeId?: number;
  serviceTypeName?: string;
  reminderType: string;
  dueDate: string;
  dueOdometer?: number;
  status: ReminderStatus;
  lastNotifiedAt?: string;
  notes?: string;
}

export interface Feedback {
  id: number;
  serviceRequestId: number;
  requestNumber: string;
  customerId: number;
  customerName: string;
  vehicleRegistration: string;
  vehicleLabel: string;
  overallRating: number;
  serviceQualityRating: number;
  staffBehaviorRating: number;
  timelinessRating: number;
  comments?: string;
  createdAt: string;
  updatedAt: string;
}

export interface AppNotification {
  id: number;
  eventType: string;
  title: string;
  message: string;
  entityType?: string;
  entityId?: number;
  linkUrl?: string;
  read: boolean;
  createdAt: string;
}

export interface AuditLog {
  id: number;
  actorId?: number;
  actorEmail?: string;
  action: string;
  entityType: string;
  entityId?: number;
  details?: string;
  createdAt: string;
}

export interface CustomerDashboardSummary {
  totalVehicles: number;
  upcomingAppointments: number;
  activeServiceRequests: number;
  completedServices: number;
  pendingInvoices: number;
  upcomingReminders: number;
  recentActivities: ServiceRequest[];
}

export interface AdminDashboardSummary {
  totalCustomers: number;
  totalVehicles: number;
  todaysAppointments: number;
  activeServiceRequests: number;
  completedServices: number;
  pendingServices: number;
  availableMechanics: number;
  monthlyRevenue: number;
  outstandingPayments: number;
  lowStockParts: number;
  averageRating: number;
  averageCompletionHours: number;
}
