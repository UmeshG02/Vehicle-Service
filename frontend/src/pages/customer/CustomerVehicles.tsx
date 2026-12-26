import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Archive, Car, Edit2, History, Loader2, Plus, Search } from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import {
  ConfirmDialog,
  EmptyState,
  Modal,
  PageHeader,
  SkeletonRows,
  StatusBadge,
} from '../../components/ui';
import type { ApiResponse, PageResponse, ServiceHistoryEntry, Vehicle } from '../../types';
import { formatCurrency, formatDate, humanizeEnum } from '../../utils/format';

const vehicleSchema = z.object({
  registrationNumber: z.string().min(4, 'Registration number required').max(30),
  vehicleType: z.enum(['CAR', 'MOTORCYCLE', 'SCOOTER', 'SUV', 'COMMERCIAL_VEHICLE', 'OTHER']),
  manufacturer: z.string().min(1, 'Required'),
  model: z.string().min(1, 'Required'),
  manufacturingYear: z.coerce.number().min(1950).max(2030),
  fuelType: z.enum(['PETROL', 'DIESEL', 'ELECTRIC', 'HYBRID', 'CNG']),
  transmissionType: z.enum(['MANUAL', 'AUTOMATIC', 'AMT', 'CVT', 'DCT', 'SINGLE_SPEED']),
  color: z.string().min(1, 'Required'),
  odometerReading: z.coerce.number().min(0, 'Must be non-negative'),
  vin: z.string().optional(),
});

type VehicleForm = z.infer<typeof vehicleSchema>;

export function CustomerVehicles() {
  const qc = useQueryClient();
  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Vehicle | null>(null);
  const [archiveTarget, setArchiveTarget] = useState<Vehicle | null>(null);
  const [historyVehicle, setHistoryVehicle] = useState<Vehicle | null>(null);

  const { data, isLoading } = useQuery({
    queryKey: ['vehicles', search, typeFilter],
    queryFn: async () => {
      const qs = new URLSearchParams({ size: '50' });
      if (search) qs.set('search', search);
      if (typeFilter) qs.set('vehicleType', typeFilter);
      const res = await api.get<ApiResponse<PageResponse<Vehicle>>>(`/vehicles?${qs.toString()}`);
      return res.data.data.content;
    },
  });

  const { data: historyData, isLoading: historyLoading } = useQuery({
    queryKey: ['vehicle-history', historyVehicle?.id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<ServiceHistoryEntry[]>>(`/vehicles/${historyVehicle!.id}/history`);
      return res.data.data;
    },
    enabled: !!historyVehicle,
  });

  const form = useForm<VehicleForm>({
    resolver: zodResolver(vehicleSchema),
    defaultValues: {
      vehicleType: 'CAR',
      fuelType: 'PETROL',
      transmissionType: 'MANUAL',
      manufacturingYear: 2024,
      odometerReading: 0,
    },
  });

  const openAdd = () => {
    setEditing(null);
    form.reset({
      registrationNumber: '',
      vehicleType: 'CAR',
      manufacturer: '',
      model: '',
      manufacturingYear: 2024,
      fuelType: 'PETROL',
      transmissionType: 'MANUAL',
      color: '',
      odometerReading: 0,
      vin: '',
    });
    setModalOpen(true);
  };

  const openEdit = (v: Vehicle) => {
    setEditing(v);
    form.reset({
      registrationNumber: v.registrationNumber,
      vehicleType: v.vehicleType,
      manufacturer: v.manufacturer,
      model: v.model,
      manufacturingYear: v.manufacturingYear,
      fuelType: v.fuelType,
      transmissionType: v.transmissionType,
      color: v.color,
      odometerReading: v.odometerReading,
      vin: v.vin || '',
    });
    setModalOpen(true);
  };

  const saveMutation = useMutation({
    mutationFn: (values: VehicleForm) =>
      editing ? api.put(`/vehicles/${editing.id}`, values) : api.post('/vehicles', values),
    onSuccess: () => {
      toast.success(editing ? 'Vehicle updated' : 'Vehicle registered');
      qc.invalidateQueries({ queryKey: ['vehicles'] });
      qc.invalidateQueries({ queryKey: ['customer-dashboard'] });
      setModalOpen(false);
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const archiveMutation = useMutation({
    mutationFn: (id: number) => api.delete(`/vehicles/${id}`),
    onSuccess: () => {
      toast.success('Vehicle archived/removed');
      qc.invalidateQueries({ queryKey: ['vehicles'] });
      setArchiveTarget(null);
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader
        title="My Vehicles"
        description="Manage registered vehicles, odometer readings, and view complete digital service history."
        actions={
          <button type="button" className="btn-primary" onClick={openAdd}>
            <Plus className="h-4 w-4" /> Add Vehicle
          </button>
        }
      />

      <div className="mb-5 flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[200px]">
          <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            className="input pl-9"
            placeholder="Search registration, make, or model..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        <select className="input w-auto" value={typeFilter} onChange={(e) => setTypeFilter(e.target.value)}>
          <option value="">All Vehicle Types</option>
          {['CAR', 'SUV', 'MOTORCYCLE', 'SCOOTER', 'COMMERCIAL_VEHICLE', 'OTHER'].map((t) => (
            <option key={t} value={t}>{humanizeEnum(t)}</option>
          ))}
        </select>
      </div>

      {isLoading ? (
        <SkeletonRows rows={3} />
      ) : !data || data.length === 0 ? (
        <EmptyState
          icon={Car}
          title="No vehicles registered"
          description="Register your first vehicle to start booking service appointments."
          action={<button type="button" className="btn-primary" onClick={openAdd}>Add Vehicle</button>}
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {data.map((v) => (
            <div key={v.id} className="card p-5 flex flex-col justify-between">
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="text-base font-bold text-[#0F172A]">
                      {v.manufacturer} {v.model}
                    </h3>
                    <p className="font-mono text-xs font-semibold text-[#2563EB]">{v.registrationNumber}</p>
                  </div>
                  <StatusBadge status="ACTIVE" label={humanizeEnum(v.vehicleType)} />
                </div>
                <dl className="mt-4 grid grid-cols-2 gap-y-2 text-xs text-slate-600">
                  <div><dt className="text-slate-400">Year</dt><dd className="font-medium text-slate-800">{v.manufacturingYear}</dd></div>
                  <div><dt className="text-slate-400">Fuel</dt><dd className="font-medium text-slate-800">{humanizeEnum(v.fuelType)}</dd></div>
                  <div><dt className="text-slate-400">Transmission</dt><dd className="font-medium text-slate-800">{humanizeEnum(v.transmissionType)}</dd></div>
                  <div><dt className="text-slate-400">Color</dt><dd className="font-medium text-slate-800">{v.color}</dd></div>
                  <div><dt className="text-slate-400">Odometer</dt><dd className="font-semibold text-[#0F172A]">{v.odometerReading.toLocaleString()} km</dd></div>
                  <div><dt className="text-slate-400">Last Service</dt><dd className="font-medium text-slate-800">{formatDate(v.lastServiceDate)}</dd></div>
                </dl>
              </div>
              <div className="mt-4 flex items-center gap-2 border-t border-slate-100 pt-3">
                <button type="button" className="btn-secondary flex-1 py-1.5 text-xs" onClick={() => setHistoryVehicle(v)}>
                  <History className="h-3.5 w-3.5" /> History
                </button>
                <button type="button" className="btn-secondary py-1.5 px-2.5 text-xs" onClick={() => openEdit(v)} title="Edit">
                  <Edit2 className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  className="btn-secondary py-1.5 px-2.5 text-xs text-red-600 hover:bg-red-50"
                  onClick={() => setArchiveTarget(v)}
                  title="Archive"
                >
                  <Archive className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Add/Edit Modal */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? 'Edit Vehicle' : 'Register New Vehicle'}
        size="lg"
      >
        <form onSubmit={form.handleSubmit((v) => saveMutation.mutate(v))} className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="label">Registration Number</label>
            <input className="input uppercase" placeholder="KA01AB1234" {...form.register('registrationNumber')} />
            {form.formState.errors.registrationNumber && (
              <p className="mt-1 text-xs text-red-600">{form.formState.errors.registrationNumber.message}</p>
            )}
          </div>
          <div>
            <label className="label">Vehicle Type</label>
            <select className="input" {...form.register('vehicleType')}>
              {['CAR', 'SUV', 'MOTORCYCLE', 'SCOOTER', 'COMMERCIAL_VEHICLE', 'OTHER'].map((t) => (
                <option key={t} value={t}>{humanizeEnum(t)}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Manufacturer</label>
            <input className="input" placeholder="Hyundai" {...form.register('manufacturer')} />
          </div>
          <div>
            <label className="label">Model</label>
            <input className="input" placeholder="Creta SX" {...form.register('model')} />
          </div>
          <div>
            <label className="label">Manufacturing Year</label>
            <input type="number" className="input" {...form.register('manufacturingYear')} />
          </div>
          <div>
            <label className="label">Color</label>
            <input className="input" placeholder="White" {...form.register('color')} />
          </div>
          <div>
            <label className="label">Fuel Type</label>
            <select className="input" {...form.register('fuelType')}>
              {['PETROL', 'DIESEL', 'ELECTRIC', 'HYBRID', 'CNG'].map((f) => (
                <option key={f} value={f}>{humanizeEnum(f)}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Transmission</label>
            <select className="input" {...form.register('transmissionType')}>
              {['MANUAL', 'AUTOMATIC', 'AMT', 'CVT', 'DCT', 'SINGLE_SPEED'].map((t) => (
                <option key={t} value={t}>{humanizeEnum(t)}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="label">Current Odometer (km)</label>
            <input type="number" className="input" {...form.register('odometerReading')} />
          </div>
          <div>
            <label className="label">VIN / Chassis (Optional)</label>
            <input className="input uppercase" {...form.register('vin')} />
          </div>
          <div className="sm:col-span-2 flex justify-end gap-2 pt-2">
            <button type="button" className="btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
            <button type="submit" className="btn-primary" disabled={saveMutation.isPending}>
              {saveMutation.isPending && <Loader2 className="h-4 w-4 animate-spin" />}
              {editing ? 'Save Changes' : 'Register Vehicle'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Archive confirmation */}
      <ConfirmDialog
        open={!!archiveTarget}
        title="Archive Vehicle?"
        description={`If ${archiveTarget?.registrationNumber} has existing service records, it will be archived safely to preserve digital history.`}
        confirmLabel="Archive"
        danger
        loading={archiveMutation.isPending}
        onCancel={() => setArchiveTarget(null)}
        onConfirm={() => archiveTarget && archiveMutation.mutate(archiveTarget.id)}
      />

      {/* Vehicle Service History Modal */}
      <Modal
        open={!!historyVehicle}
        onClose={() => setHistoryVehicle(null)}
        title={`Service History — ${historyVehicle?.registrationNumber ?? ''}`}
        size="xl"
      >
        {historyLoading ? (
          <SkeletonRows rows={3} />
        ) : !historyData || historyData.length === 0 ? (
          <p className="text-sm text-slate-500 py-6 text-center">No service history found for this vehicle.</p>
        ) : (
          <div className="space-y-3">
            {historyData.map((h) => (
              <div key={h.serviceRequestId} className="rounded-lg border border-slate-200 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="font-mono text-xs font-bold text-[#2563EB]">{h.requestNumber}</span>
                    <span className="mx-2 text-slate-300">|</span>
                    <span className="font-semibold text-[#0F172A]">{h.serviceTypeName}</span>
                  </div>
                  <StatusBadge status={h.status} />
                </div>
                <div className="mt-2 grid gap-2 text-xs text-slate-600 sm:grid-cols-3">
                  <div>Date: <strong>{formatDate(h.serviceDate)}</strong></div>
                  <div>Odometer: <strong>{h.odometerReading.toLocaleString()} km</strong></div>
                  <div>Total Cost: <strong>{formatCurrency(h.totalCost)}</strong></div>
                </div>
                {h.partsReplaced.length > 0 && (
                  <p className="mt-2 text-xs text-slate-600">
                    <strong>Parts:</strong> {h.partsReplaced.join(', ')}
                  </p>
                )}
                {h.finalServiceNotes && (
                  <p className="mt-1 text-xs text-slate-500">{h.finalServiceNotes}</p>
                )}
              </div>
            ))}
          </div>
        )}
      </Modal>
    </div>
  );
}
