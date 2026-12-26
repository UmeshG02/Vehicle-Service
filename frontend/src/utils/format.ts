export function formatCurrency(value?: number | string | null): string {
  const num = Number(value ?? 0);
  if (Number.isNaN(num)) return '₹0.00';
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num);
}

export function formatDate(value?: string | null): string {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function humanizeEnum(value?: string | null): string {
  if (!value) return '—';
  return value
    .toLowerCase()
    .split('_')
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
    .join(' ');
}

export function statusColorClass(status?: string | null): string {
  switch (status) {
    case 'CONFIRMED':
    case 'APPROVED':
    case 'PAID':
    case 'READY_FOR_DELIVERY':
    case 'DELIVERED':
    case 'COMPLETED':
    case 'SERVICE_COMPLETED':
    case 'ACTIVE':
      return 'bg-emerald-50 text-emerald-700 border-emerald-200';
    case 'IN_PROGRESS':
    case 'ASSIGNED':
    case 'CHECKED_IN':
    case 'QUALITY_CHECK':
    case 'INSPECTION_IN_PROGRESS':
      return 'bg-blue-50 text-blue-700 border-blue-200';
    case 'PENDING':
    case 'ESTIMATE_PENDING':
    case 'AWAITING_CUSTOMER_APPROVAL':
    case 'WAITING_FOR_PARTS':
    case 'PARTIALLY_PAID':
    case 'DUE':
    case 'UPCOMING':
      return 'bg-amber-50 text-amber-700 border-amber-200';
    case 'REJECTED':
    case 'CANCELLED':
    case 'UNPAID':
    case 'OVERDUE':
    case 'NO_SHOW':
      return 'bg-red-50 text-red-700 border-red-200';
    default:
      return 'bg-slate-100 text-slate-700 border-slate-200';
  }
}
