import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { History, Plus, Search, Wrench } from 'lucide-react';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { Modal, PageHeader, SkeletonRows, StatusBadge } from '../../components/ui';
import type {
  ApiResponse,
  AuditLog,
  Feedback,
  InventoryTransaction,
  MechanicSpecialization,
  PageResponse,
  PartCategory,
  Role,
  ServiceType,
  SparePart,
  User,
} from '../../types';
import { formatCurrency, formatDateTime, humanizeEnum } from '../../utils/format';

export function InventoryManagementPage() {
  const qc = useQueryClient();
  const [search, setSearch] = useState('');
  const [lowOnly, setLowOnly] = useState(false);
  const [addOpen, setAddOpen] = useState(false);
  const [adjTarget, setAdjTarget] = useState<SparePart | null>(null);
  const [txTarget, setTxTarget] = useState<SparePart | null>(null);
  const [adjType, setAdjType] = useState<'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT'>('STOCK_IN');
  const [adjQty, setAdjQty] = useState(5);
  const [adjNote, setAdjNote] = useState('');

  const [form, setForm] = useState({
    sku: '',
    name: '',
    category: 'FILTERS' as PartCategory,
    manufacturer: '',
    purchasePrice: 0,
    sellingPrice: 0,
    taxRate: 18,
    availableQuantity: 10,
    reorderLevel: 5,
    storageLocation: '',
  });

  const { data, isLoading } = useQuery({
    queryKey: ['parts', search, lowOnly],
    queryFn: async () => {
      const qs = new URLSearchParams({ size: '100' });
      if (search) qs.set('search', search);
      if (lowOnly) qs.set('lowStockOnly', 'true');
      return (await api.get<ApiResponse<PageResponse<SparePart>>>(`/parts?${qs.toString()}`)).data.data.content;
    },
  });

  const { data: txData } = useQuery({
    queryKey: ['part-tx', txTarget?.id],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<InventoryTransaction>>>(`/parts/${txTarget!.id}/transactions?size=30`)).data.data.content,
    enabled: !!txTarget,
  });

  const createMut = useMutation({
    mutationFn: () => api.post('/parts', form),
    onSuccess: () => {
      toast.success('Spare part added');
      setAddOpen(false);
      qc.invalidateQueries({ queryKey: ['parts'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const adjustMut = useMutation({
    mutationFn: () =>
      api.post(`/parts/${adjTarget!.id}/stock-adjustments`, {
        transactionType: adjType,
        quantity: adjQty,
        notes: adjNote || 'Manual stock adjustment',
      }),
    onSuccess: () => {
      toast.success('Inventory stock updated');
      setAdjTarget(null);
      qc.invalidateQueries({ queryKey: ['parts'] });
      qc.invalidateQueries({ queryKey: ['low-stock'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader
        title="Spare Parts Inventory"
        description="Track stock levels, reservations, reorder thresholds, and full movement ledger."
        actions={
          <button type="button" className="btn-primary" onClick={() => setAddOpen(true)}>
            <Plus className="h-4 w-4" /> Add Spare Part
          </button>
        }
      />

      <div className="mb-4 flex flex-wrap items-center gap-3">
        <div className="relative flex-1 min-w-[200px] max-w-sm">
          <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input className="input pl-9" placeholder="Search SKU, name, brand..." value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <label className="flex items-center gap-2 text-xs font-medium text-slate-700 cursor-pointer">
          <input type="checkbox" checked={lowOnly} onChange={(e) => setLowOnly(e.target.checked)} />
          Low-stock only
        </label>
      </div>

      {isLoading ? (
        <SkeletonRows rows={5} />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">SKU</th>
                <th className="px-4 py-3">Part</th>
                <th className="px-4 py-3">Category</th>
                <th className="px-4 py-3 text-right">Sell Price</th>
                <th className="px-4 py-3 text-right">Avail</th>
                <th className="px-4 py-3 text-right">Resv</th>
                <th className="px-4 py-3">Alert</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.map((p) => (
                <tr key={p.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-mono text-xs font-bold">{p.sku}</td>
                  <td className="px-4 py-3">
                    <div className="font-medium text-[#0F172A]">{p.name}</div>
                    <div className="text-xs text-slate-500">{p.manufacturer} · Loc: {p.storageLocation || '—'}</div>
                  </td>
                  <td className="px-4 py-3 text-xs">{humanizeEnum(p.category)}</td>
                  <td className="px-4 py-3 text-right font-medium">{formatCurrency(p.sellingPrice)}</td>
                  <td className="px-4 py-3 text-right font-bold">{p.availableQuantity}</td>
                  <td className="px-4 py-3 text-right text-slate-500">{p.reservedQuantity}</td>
                  <td className="px-4 py-3">
                    <StatusBadge
                      status={p.outOfStock ? 'OVERDUE' : p.lowStock ? 'DUE' : 'PAID'}
                      label={p.outOfStock ? 'Out' : p.lowStock ? 'Low' : 'OK'}
                    />
                  </td>
                  <td className="px-4 py-3 text-right space-x-1.5 whitespace-nowrap">
                    <button type="button" className="btn-primary py-1 px-2 text-xs" onClick={() => setAdjTarget(p)}>
                      Adjust
                    </button>
                    <button type="button" className="btn-secondary py-1 px-2 text-xs" onClick={() => setTxTarget(p)}>
                      <History className="h-3.5 w-3.5" /> Ledger
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={addOpen} onClose={() => setAddOpen(false)} title="Add Spare Part" size="lg">
        <div className="grid gap-3 sm:grid-cols-2">
          <div><label className="label">SKU</label><input className="input uppercase" value={form.sku} onChange={(e) => setForm({ ...form, sku: e.target.value })} /></div>
          <div><label className="label">Part Name</label><input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
          <div>
            <label className="label">Category</label>
            <select className="input" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value as PartCategory })}>
              {['ENGINE_PARTS', 'BRAKE_COMPONENTS', 'FILTERS', 'LUBRICANTS', 'BATTERIES', 'ELECTRICAL_COMPONENTS', 'TIRES', 'TRANSMISSION_PARTS', 'AC_COMPONENTS', 'ACCESSORIES'].map((c) => (
                <option key={c} value={c}>{humanizeEnum(c)}</option>
              ))}
            </select>
          </div>
          <div><label className="label">Manufacturer</label><input className="input" value={form.manufacturer} onChange={(e) => setForm({ ...form, manufacturer: e.target.value })} /></div>
          <div><label className="label">Purchase Price</label><input type="number" className="input" value={form.purchasePrice} onChange={(e) => setForm({ ...form, purchasePrice: Number(e.target.value) })} /></div>
          <div><label className="label">Selling Price</label><input type="number" className="input" value={form.sellingPrice} onChange={(e) => setForm({ ...form, sellingPrice: Number(e.target.value) })} /></div>
          <div><label className="label">Initial Quantity</label><input type="number" className="input" value={form.availableQuantity} onChange={(e) => setForm({ ...form, availableQuantity: Number(e.target.value) })} /></div>
          <div><label className="label">Reorder Level</label><input type="number" className="input" value={form.reorderLevel} onChange={(e) => setForm({ ...form, reorderLevel: Number(e.target.value) })} /></div>
        </div>
        <div className="mt-4 flex justify-end gap-2">
          <button type="button" className="btn-secondary" onClick={() => setAddOpen(false)}>Cancel</button>
          <button type="button" className="btn-primary" onClick={() => createMut.mutate()}>Save Part</button>
        </div>
      </Modal>

      <Modal open={!!adjTarget} onClose={() => setAdjTarget(null)} title={`Adjust Stock — ${adjTarget?.sku ?? ''}`}>
        <div className="space-y-3">
          <div>
            <label className="label">Transaction Type</label>
            <select className="input" value={adjType} onChange={(e) => setAdjType(e.target.value as any)}>
              <option value="STOCK_IN">STOCK_IN (Add inventory)</option>
              <option value="STOCK_OUT">STOCK_OUT (Deduct inventory)</option>
              <option value="ADJUSTMENT">ADJUSTMENT (Signed delta)</option>
            </select>
          </div>
          <div><label className="label">Quantity</label><input type="number" className="input" value={adjQty} onChange={(e) => setAdjQty(Number(e.target.value))} /></div>
          <div><label className="label">Notes</label><input className="input" value={adjNote} onChange={(e) => setAdjNote(e.target.value)} /></div>
          <div className="flex justify-end gap-2">
            <button type="button" className="btn-secondary" onClick={() => setAdjTarget(null)}>Cancel</button>
            <button type="button" className="btn-primary" onClick={() => adjustMut.mutate()}>Apply</button>
          </div>
        </div>
      </Modal>

      <Modal open={!!txTarget} onClose={() => setTxTarget(null)} title={`Stock Movement Ledger — ${txTarget?.sku ?? ''}`} size="lg">
        <div className="space-y-2 text-xs">
          {txData?.map((t) => (
            <div key={t.id} className="flex items-center justify-between rounded-lg border border-slate-200 p-3">
              <div>
                <span className="font-bold text-[#0F172A]">{t.transactionType}</span>
                <span className="ml-2 text-slate-500">({t.previousAvailable} → {t.newAvailable})</span>
                {t.notes && <p className="text-slate-500">{t.notes}</p>}
              </div>
              <div className="text-right text-slate-400">
                <div>{t.performedByName}</div>
                <div>{formatDateTime(t.createdAt)}</div>
              </div>
            </div>
          ))}
        </div>
      </Modal>
    </div>
  );
}

export function AdminUsersPage({ roleFilter }: { roleFilter?: Role }) {
  const qc = useQueryClient();
  const [search, setSearch] = useState('');
  const [addOpen, setAddOpen] = useState(false);
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    mobileNumber: '+91 9800000099',
    password: '',
    role: 'MECHANIC' as Role,
    specialization: 'GENERAL_MAINTENANCE' as MechanicSpecialization,
    experienceYears: 3,
    maxActiveJobs: 4,
  });

  const { data, isLoading } = useQuery({
    queryKey: ['admin-users', roleFilter, search],
    queryFn: async () => {
      const qs = new URLSearchParams({ size: '50' });
      if (roleFilter) qs.set('role', roleFilter);
      if (search) qs.set('search', search);
      return (await api.get<ApiResponse<PageResponse<User>>>(`/admin/users?${qs.toString()}`)).data.data.content;
    },
  });

  const toggleMut = useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) => api.patch(`/admin/users/${id}/status`, { active }),
    onSuccess: () => {
      toast.success('Account status updated');
      qc.invalidateQueries({ queryKey: ['admin-users'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const createStaffMut = useMutation({
    mutationFn: () => api.post('/admin/staff', form),
    onSuccess: () => {
      toast.success('Staff account provisioned');
      setAddOpen(false);
      qc.invalidateQueries({ queryKey: ['admin-users'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader
        title={roleFilter ? `${humanizeEnum(roleFilter)} Management` : 'Staff & User Accounts'}
        description={
          roleFilter === 'CUSTOMER'
            ? 'View registered vehicle owners and manage account activation.'
            : 'Provision service advisors or mechanics and control account activation.'
        }
        actions={
          roleFilter === 'CUSTOMER' ? undefined : (
            <button type="button" className="btn-primary" onClick={() => setAddOpen(true)}>
              <Plus className="h-4 w-4" /> Provision Staff
            </button>
          )
        }
      />

      <div className="mb-4 relative max-w-sm">
        <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
        <input className="input pl-9" placeholder="Search users..." value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">User</th>
                <th className="px-4 py-3">Role</th>
                <th className="px-4 py-3">Mobile</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.map((u) => (
                <tr key={u.id}>
                  <td className="px-4 py-3">
                    <div className="font-semibold text-[#0F172A]">{u.fullName}</div>
                    <div className="text-xs text-slate-500">{u.email}</div>
                  </td>
                  <td className="px-4 py-3 text-xs font-medium">{humanizeEnum(u.role)}</td>
                  <td className="px-4 py-3 text-xs">{u.mobileNumber}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={u.active ? 'ACTIVE' : 'CANCELLED'} label={u.active ? 'Active' : 'Disabled'} />
                  </td>
                  <td className="px-4 py-3 text-right">
                    <button
                      type="button"
                      className={u.active ? 'btn-secondary py-1 text-xs text-red-600' : 'btn-primary py-1 text-xs'}
                      onClick={() => toggleMut.mutate({ id: u.id, active: !u.active })}
                    >
                      {u.active ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={addOpen} onClose={() => setAddOpen(false)} title="Provision Staff Account">
        <div className="space-y-3">
          <div><label className="label">Full Name</label><input className="input" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></div>
          <div><label className="label">Email</label><input type="email" className="input" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div><label className="label">Mobile</label><input className="input" value={form.mobileNumber} onChange={(e) => setForm({ ...form, mobileNumber: e.target.value })} /></div>
          <div><label className="label">Temporary Password</label><input type="password" className="input" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /></div>
          <div>
            <label className="label">Role</label>
            <select className="input" value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value as Role })}>
              <option value="SERVICE_ADVISOR">Service Advisor</option>
              <option value="MECHANIC">Mechanic</option>
              <option value="ADMIN">Administrator</option>
            </select>
          </div>
          {form.role === 'MECHANIC' && (
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="label">Specialization</label>
                <select className="input" value={form.specialization} onChange={(e) => setForm({ ...form, specialization: e.target.value as MechanicSpecialization })}>
                  {['GENERAL_MAINTENANCE', 'ENGINE_REPAIR', 'ELECTRICAL_SYSTEMS', 'BRAKE_SYSTEMS', 'TRANSMISSION', 'AC_SYSTEMS', 'EV_MAINTENANCE'].map((s) => (
                    <option key={s} value={s}>{humanizeEnum(s)}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="label">Max Active Jobs</label>
                <input type="number" className="input" value={form.maxActiveJobs} onChange={(e) => setForm({ ...form, maxActiveJobs: Number(e.target.value) })} />
              </div>
            </div>
          )}
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" className="btn-secondary" onClick={() => setAddOpen(false)}>Cancel</button>
            <button type="button" className="btn-primary" onClick={() => createStaffMut.mutate()}>Create Account</button>
          </div>
        </div>
      </Modal>
    </div>
  );
}

export function AdminServiceTypesPage() {
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState({
    name: '',
    description: '',
    estimatedDurationMinutes: 90,
    basePrice: 1200,
    defaultIntervalDays: 180,
    defaultIntervalKm: 10000,
    taxRate: 18,
  });

  const { data, isLoading } = useQuery({
    queryKey: ['admin-service-types'],
    queryFn: async () => (await api.get<ApiResponse<ServiceType[]>>('/service-types?activeOnly=false')).data.data,
  });

  const addMut = useMutation({
    mutationFn: () => api.post('/service-types', form),
    onSuccess: () => {
      toast.success('Service category added');
      setOpen(false);
      qc.invalidateQueries({ queryKey: ['admin-service-types'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const toggleMut = useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) => api.patch(`/service-types/${id}/status`, { active }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['admin-service-types'] }),
  });

  return (
    <div>
      <PageHeader
        title="Service Types & Pricing"
        description="Configure service catalog categories, labor pricing, tax rates, and maintenance intervals."
        actions={<button type="button" className="btn-primary" onClick={() => setOpen(true)}><Wrench className="h-4 w-4" /> Add Service Type</button>}
      />
      {isLoading ? (
        <SkeletonRows rows={4} />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Name</th>
                <th className="px-4 py-3">Duration</th>
                <th className="px-4 py-3 text-right">Base Price</th>
                <th className="px-4 py-3">Reminder Interval</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.map((st) => (
                <tr key={st.id}>
                  <td className="px-4 py-3"><div className="font-semibold">{st.name}</div><div className="text-xs text-slate-500">{st.description}</div></td>
                  <td className="px-4 py-3 text-xs">{st.estimatedDurationMinutes} mins</td>
                  <td className="px-4 py-3 text-right font-semibold">{formatCurrency(st.basePrice)}</td>
                  <td className="px-4 py-3 text-xs">{st.defaultIntervalDays}d / {st.defaultIntervalKm.toLocaleString()} km</td>
                  <td className="px-4 py-3"><StatusBadge status={st.active ? 'ACTIVE' : 'CANCELLED'} label={st.active ? 'Active' : 'Inactive'} /></td>
                  <td className="px-4 py-3 text-right">
                    <button type="button" className="btn-secondary py-1 text-xs" onClick={() => toggleMut.mutate({ id: st.id, active: !st.active })}>
                      {st.active ? 'Disable' : 'Enable'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal open={open} onClose={() => setOpen(false)} title="New Service Type">
        <div className="space-y-3">
          <div><label className="label">Name</label><input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /></div>
          <div><label className="label">Description</label><textarea className="input" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} /></div>
          <div className="grid grid-cols-2 gap-3">
            <div><label className="label">Duration (min)</label><input type="number" className="input" value={form.estimatedDurationMinutes} onChange={(e) => setForm({ ...form, estimatedDurationMinutes: Number(e.target.value) })} /></div>
            <div><label className="label">Base Price (INR)</label><input type="number" className="input" value={form.basePrice} onChange={(e) => setForm({ ...form, basePrice: Number(e.target.value) })} /></div>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" className="btn-secondary" onClick={() => setOpen(false)}>Cancel</button>
            <button type="button" className="btn-primary" onClick={() => addMut.mutate()}>Save</button>
          </div>
        </div>
      </Modal>
    </div>
  );
}

export function AdminAuditLogsPage() {
  const [search, setSearch] = useState('');
  const { data, isLoading } = useQuery({
    queryKey: ['audit-logs', search],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<AuditLog>>>(`/admin/audit-logs?size=50${search ? `&search=${encodeURIComponent(search)}` : ''}`)).data.data.content,
  });

  return (
    <div>
      <PageHeader title="Audit Logs" description="Immutable security and operational event trail for sensitive actions." />
      <div className="mb-4 relative max-w-sm">
        <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
        <input className="input pl-9" placeholder="Filter actor or details..." value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>
      {isLoading ? (
        <SkeletonRows rows={5} />
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 bg-slate-50 font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Timestamp</th>
                <th className="px-4 py-3">Actor</th>
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Entity</th>
                <th className="px-4 py-3">Details</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.map((a) => (
                <tr key={a.id}>
                  <td className="px-4 py-2.5 whitespace-nowrap text-slate-500">{formatDateTime(a.createdAt)}</td>
                  <td className="px-4 py-2.5 font-medium">{a.actorEmail || 'system'}</td>
                  <td className="px-4 py-2.5"><span className="rounded bg-slate-100 px-2 py-0.5 font-mono font-semibold text-[#0F172A]">{a.action}</span></td>
                  <td className="px-4 py-2.5">{a.entityType} {a.entityId ? `#${a.entityId}` : ''}</td>
                  <td className="px-4 py-2.5 text-slate-600">{a.details}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

export function AdminFeedbackListPage() {
  const { data, isLoading } = useQuery({
    queryKey: ['admin-feedback'],
    queryFn: async () => (await api.get<ApiResponse<PageResponse<Feedback>>>('/feedback?size=50')).data.data.content,
  });

  return (
    <div>
      <PageHeader title="Customer Feedback" description="All customer reviews and service quality ratings." />
      {isLoading ? (
        <SkeletonRows rows={3} />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {data?.map((f) => (
            <div key={f.id} className="card p-5">
              <div className="flex items-center justify-between">
                <span className="font-semibold text-[#0F172A]">{f.customerName}</span>
                <span className="rounded-full bg-amber-50 border border-amber-200 px-2.5 py-0.5 text-xs font-bold text-amber-700">
                  {f.overallRating} / 5
                </span>
              </div>
              <p className="text-xs text-slate-500">{f.requestNumber} · {f.vehicleLabel} ({f.vehicleRegistration})</p>
              <p className="mt-2 text-sm text-slate-700">{f.comments || 'No comment provided.'}</p>
              <div className="mt-3 flex gap-4 text-[11px] text-slate-500">
                <span>Quality: {f.serviceQualityRating}/5</span>
                <span>Staff: {f.staffBehaviorRating}/5</span>
                <span>Timeliness: {f.timelinessRating}/5</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
