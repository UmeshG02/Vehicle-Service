import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Download, Eye, FileText, History, Printer } from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { EmptyState, Modal, PageHeader, SkeletonRows, StatusBadge } from '../../components/ui';
import type { ApiResponse, Invoice, PageResponse, ServiceHistoryEntry, Vehicle } from '../../types';
import { formatCurrency, formatDate } from '../../utils/format';

export function CustomerInvoicesPage() {
  const [selected, setSelected] = useState<Invoice | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ['invoices'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Invoice>>>('/invoices?size=50');
      return res.data.data.content;
    },
  });

  const downloadPdf = async (inv: Invoice) => {
    try {
      const res = await api.get(`/invoices/${inv.id}/pdf`, { responseType: 'blob' });
      const url = URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }));
      const a = document.createElement('a');
      a.href = url;
      a.download = `${inv.invoiceNumber}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      toast.error(getApiError(err, 'Failed to download PDF'));
    }
  };

  return (
    <div>
      <PageHeader title="Invoices" description="View finalized tax invoices, payment status, and download A4 PDF copies." />
      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : !data || data.length === 0 ? (
        <EmptyState icon={FileText} title="No invoices yet" description="Invoices appear here once your vehicle service is completed." />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Invoice #</th>
                <th className="px-4 py-3">Vehicle / Service Ref</th>
                <th className="px-4 py-3">Date</th>
                <th className="px-4 py-3 text-right">Total</th>
                <th className="px-4 py-3 text-right">Balance</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.map((inv) => (
                <tr key={inv.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-mono text-xs font-bold text-[#0F172A]">{inv.invoiceNumber}</td>
                  <td className="px-4 py-3">
                    <div className="font-medium">{inv.vehicleLabel} ({inv.vehicleRegistration})</div>
                    <div className="text-xs text-slate-500">{inv.requestNumber}</div>
                  </td>
                  <td className="px-4 py-3 text-xs">{formatDate(inv.invoiceDate)}</td>
                  <td className="px-4 py-3 text-right font-semibold">{formatCurrency(inv.grandTotal)}</td>
                  <td className="px-4 py-3 text-right">{formatCurrency(inv.outstandingAmount)}</td>
                  <td className="px-4 py-3"><StatusBadge status={inv.paymentStatus} /></td>
                  <td className="px-4 py-3 text-right space-x-2 whitespace-nowrap">
                    <button type="button" onClick={() => setSelected(inv)} className="btn-secondary py-1 px-2.5 text-xs">
                      <Eye className="h-3.5 w-3.5" /> View
                    </button>
                    <button type="button" onClick={() => downloadPdf(inv)} className="btn-primary py-1 px-2.5 text-xs">
                      <Download className="h-3.5 w-3.5" /> PDF
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={!!selected} onClose={() => setSelected(null)} title={`Invoice ${selected?.invoiceNumber ?? ''}`} size="lg">
        {selected && (
          <div className="space-y-4 text-sm">
            <div className="flex justify-between border-b border-slate-200 pb-3">
              <div>
                <p className="font-bold text-[#0F172A]">{selected.serviceCenterName}</p>
                <p className="text-xs text-slate-500">{selected.serviceCenterAddress}</p>
                <p className="text-xs text-slate-500">{selected.serviceCenterPhone}</p>
              </div>
              <div className="text-right">
                <StatusBadge status={selected.paymentStatus} />
                <p className="mt-1 text-xs text-slate-500">Date: {formatDate(selected.invoiceDate)}</p>
              </div>
            </div>
            <table className="w-full text-xs">
              <thead className="border-b border-slate-200 text-slate-500">
                <tr>
                  <th className="py-2 text-left">Item</th>
                  <th className="py-2 text-center">Qty</th>
                  <th className="py-2 text-right">Price</th>
                  <th className="py-2 text-right">Tax</th>
                  <th className="py-2 text-right">Total</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {selected.items.map((it) => (
                  <tr key={it.id}>
                    <td className="py-2">{it.description}</td>
                    <td className="py-2 text-center">{it.quantity}</td>
                    <td className="py-2 text-right">{formatCurrency(it.unitPrice)}</td>
                    <td className="py-2 text-right">{formatCurrency(it.taxAmount)} ({it.taxRate}%)</td>
                    <td className="py-2 text-right font-semibold">{formatCurrency(it.lineTotal + it.taxAmount)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            <div className="ml-auto max-w-xs space-y-1 text-xs border-t border-slate-200 pt-3">
              <div className="flex justify-between"><span>Subtotal</span><strong>{formatCurrency(selected.subtotal)}</strong></div>
              <div className="flex justify-between"><span>Discount</span><strong>-{formatCurrency(selected.discountAmount)}</strong></div>
              <div className="flex justify-between"><span>Tax</span><strong>{formatCurrency(selected.taxAmount)}</strong></div>
              <div className="flex justify-between text-base font-bold text-[#2563EB] pt-1">
                <span>Grand Total</span><span>{formatCurrency(selected.grandTotal)}</span>
              </div>
              <div className="flex justify-between text-emerald-700"><span>Paid</span><strong>{formatCurrency(selected.amountPaid)}</strong></div>
              <div className="flex justify-between text-red-600"><span>Outstanding</span><strong>{formatCurrency(selected.outstandingAmount)}</strong></div>
            </div>
            <div className="flex justify-end gap-2 pt-2 no-print">
              <button type="button" className="btn-secondary" onClick={() => window.print()}>
                <Printer className="h-4 w-4" /> Print
              </button>
              <button type="button" className="btn-primary" onClick={() => downloadPdf(selected)}>
                <Download className="h-4 w-4" /> Download A4 PDF
              </button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}

export function CustomerServiceHistoryPage() {
  const [vehicleId, setVehicleId] = useState<string>('');
  const { data: vehicles } = useQuery({
    queryKey: ['vehicles-for-history'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Vehicle>>>('/vehicles?size=50&includeArchived=true');
      return res.data.data.content;
    },
  });

  const activeVid = vehicleId ? Number(vehicleId) : vehicles?.[0]?.id;

  const { data: history, isLoading } = useQuery({
    queryKey: ['service-history-page', activeVid],
    queryFn: async () => {
      const res = await api.get<ApiResponse<ServiceHistoryEntry[]>>(`/vehicles/${activeVid}/history`);
      return res.data.data;
    },
    enabled: !!activeVid,
  });

  return (
    <div>
      <PageHeader
        title="Digital Service History"
        description="Chronological maintenance records generated directly from completed service requests."
        actions={
          vehicles && vehicles.length > 0 ? (
            <select className="input w-auto" value={activeVid || ''} onChange={(e) => setVehicleId(e.target.value)}>
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.registrationNumber} — {v.manufacturer} {v.model}
                </option>
              ))}
            </select>
          ) : undefined
        }
      />

      {isLoading ? (
        <SkeletonRows rows={3} />
      ) : !history || history.length === 0 ? (
        <EmptyState icon={History} title="No service history yet" description="Completed services for this vehicle will appear chronologically here." />
      ) : (
        <div className="space-y-4">
          {history.map((h) => (
            <div key={h.serviceRequestId} className="card p-5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <span className="font-mono text-xs font-bold text-[#2563EB]">{h.requestNumber}</span>
                  <span className="mx-2 text-slate-300">|</span>
                  <span className="font-bold text-[#0F172A]">{h.serviceTypeName}</span>
                </div>
                <StatusBadge status={h.status} />
              </div>
              <div className="mt-3 grid gap-2 text-xs text-slate-600 sm:grid-cols-4">
                <div>Service Date: <strong>{formatDate(h.serviceDate)}</strong></div>
                <div>Odometer: <strong>{h.odometerReading.toLocaleString()} km</strong></div>
                <div>Mechanic: <strong>{h.mechanicName}</strong></div>
                <div>Total: <strong>{formatCurrency(h.totalCost)}</strong></div>
              </div>
              {h.partsReplaced.length > 0 && (
                <p className="mt-2 text-xs text-slate-600">
                  <strong>Parts Replaced:</strong> {h.partsReplaced.join(', ')}
                </p>
              )}
              {h.nextServiceDate && (
                <p className="mt-1 text-xs text-emerald-700">
                  Next recommended service: <strong>{formatDate(h.nextServiceDate)}</strong>
                  {h.nextServiceOdometer ? ` or ${h.nextServiceOdometer.toLocaleString()} km` : ''}
                </p>
              )}
              {h.finalServiceNotes && <p className="mt-2 text-xs text-slate-500">{h.finalServiceNotes}</p>}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
