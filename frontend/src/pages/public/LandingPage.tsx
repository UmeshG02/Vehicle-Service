import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  ArrowRight,
  CalendarCheck,
  Car,
  CheckCircle2,
  ClipboardList,
  Clock,
  ShieldCheck,
  Wrench,
  Activity,
  FileText,
  BellRing,
} from 'lucide-react';
import { api } from '../../api/client';
import type { ApiResponse, ServiceType } from '../../types';
import { formatCurrency } from '../../utils/format';

export function LandingPage() {
  const { data: serviceTypes } = useQuery({
    queryKey: ['public-service-types'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<ServiceType[]>>('/service-types?activeOnly=true');
      return res.data.data;
    },
  });

  return (
    <div className="min-h-screen bg-[#F8FAFC] text-[#0F172A]">
      {/* Navbar */}
      <header className="sticky top-0 z-40 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#0F172A] text-white">
              <Car className="h-5 w-5" />
            </div>
            <span className="text-lg font-extrabold tracking-tight text-[#0F172A]">
              AutoCare<span className="text-[#2563EB]">360</span>
            </span>
          </Link>
          <nav className="hidden items-center gap-6 text-sm font-medium text-slate-600 md:flex">
            <a href="#services" className="hover:text-[#0F172A]">Services</a>
            <a href="#how-it-works" className="hover:text-[#0F172A]">How It Works</a>
            <a href="#features" className="hover:text-[#0F172A]">Features</a>
            <a href="#tracking" className="hover:text-[#0F172A]">Live Tracking</a>
            <a href="#contact" className="hover:text-[#0F172A]">Contact</a>
          </nav>
          <div className="flex items-center gap-2.5">
            <Link to="/login" className="btn-secondary">
              Sign In
            </Link>
            <Link to="/register" className="btn-primary">
              Register
            </Link>
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="relative overflow-hidden bg-[#0F172A] text-white">
        <div className="mx-auto grid max-w-7xl gap-10 px-4 py-20 sm:px-6 lg:grid-cols-12 lg:items-center lg:px-8 lg:py-24">
          <div className="lg:col-span-7">
            <div className="inline-flex items-center gap-2 rounded-full border border-blue-500/40 bg-blue-500/10 px-3 py-1 text-xs font-semibold text-blue-300">
              <ShieldCheck className="h-3.5 w-3.5" />
              Role-Based Automobile Service Management Platform
            </div>
            <h1 className="mt-5 text-4xl font-extrabold tracking-tight sm:text-5xl lg:text-6xl leading-tight">
              Precision Vehicle Care, <span className="text-blue-400">Tracked in Real Time.</span>
            </h1>
            <p className="mt-5 max-w-2xl text-base text-slate-300 sm:text-lg leading-relaxed">
              AutoCare360 connects vehicle owners, service advisors, mechanics, and workshop administrators in one
              unified workflow — from digital booking and cost-estimate approvals to spare-parts tracking, quality
              checks, PDF invoicing, and automated maintenance reminders.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/register" className="btn-primary px-6 py-3 text-base">
                Book a Service <ArrowRight className="h-4 w-4" />
              </Link>
              <Link
                to="/login"
                className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-600 bg-slate-800 px-6 py-3 text-base font-medium text-white transition hover:bg-slate-700"
              >
                Staff & Customer Portals
              </Link>
            </div>
          </div>

          <div className="lg:col-span-5">
            <div className="rounded-2xl border border-slate-700 bg-slate-800/80 p-6 shadow-2xl">
              <p className="text-xs font-semibold uppercase tracking-wider text-blue-400">
                Sample Workflow Overview
              </p>
              <div className="mt-4 space-y-3">
                {[
                  { icon: CalendarCheck, label: 'Online Slot Booking', desc: 'Capacity-checked appointments' },
                  { icon: ClipboardList, label: 'Digital Job Card & Estimate', desc: 'Customer approval before work begins' },
                  { icon: Wrench, label: 'Certified Mechanic Execution', desc: 'Checklist tasks & parts ledger' },
                  { icon: Activity, label: 'Live WebSocket Updates', desc: 'Instant status timeline alerts' },
                  { icon: FileText, label: 'Tax Invoice & Reminders', desc: 'A4 PDF download & due schedules' },
                ].map((step) => (
                  <div
                    key={step.label}
                    className="flex items-start gap-3 rounded-xl border border-slate-700/80 bg-slate-900/60 p-3"
                  >
                    <step.icon className="mt-0.5 h-5 w-5 shrink-0 text-blue-400" />
                    <div>
                      <p className="text-sm font-semibold text-white">{step.label}</p>
                      <p className="text-xs text-slate-400">{step.desc}</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Service Categories (loaded from live backend API) */}
      <section id="services" className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="text-center max-w-2xl mx-auto">
          <h2 className="text-3xl font-bold tracking-tight text-[#0F172A]">Service Categories</h2>
          <p className="mt-2 text-sm text-slate-600">
            Transparent base labor pricing loaded directly from our service center catalog.
          </p>
        </div>
        <div className="mt-10 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {serviceTypes && serviceTypes.length > 0 ? (
            serviceTypes.map((st) => (
              <div key={st.id} className="card p-5 flex flex-col justify-between transition hover:border-blue-300">
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <h3 className="text-base font-bold text-[#0F172A]">{st.name}</h3>
                    <span className="rounded-full bg-blue-50 px-2.5 py-0.5 text-xs font-semibold text-[#2563EB]">
                      {formatCurrency(st.basePrice)}
                    </span>
                  </div>
                  <p className="mt-2 text-sm text-slate-600">{st.description}</p>
                </div>
                <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-500">
                  <span className="inline-flex items-center gap-1">
                    <Clock className="h-3.5 w-3.5" /> ~{st.estimatedDurationMinutes} mins
                  </span>
                  <Link to="/register" className="font-semibold text-[#2563EB] hover:underline">
                    Book now →
                  </Link>
                </div>
              </div>
            ))
          ) : (
            <div className="sm:col-span-2 lg:col-span-3 card p-8 text-center text-sm text-slate-500">
              Start the AutoCare360 backend API to view live service catalog categories and base prices.
            </div>
          )}
        </div>
      </section>

      {/* How It Works */}
      <section id="how-it-works" className="border-y border-slate-200 bg-white py-16">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <h2 className="text-center text-3xl font-bold tracking-tight text-[#0F172A]">How AutoCare360 Works</h2>
          <div className="mt-10 grid gap-6 md:grid-cols-4">
            {[
              { step: '01', title: 'Register & Add Vehicle', desc: 'Create your customer account and register cars, SUVs, bikes, or EVs.' },
              { step: '02', title: 'Book an Available Slot', desc: 'Choose your service category, date, and real-time open workshop slot.' },
              { step: '03', title: 'Approve Estimate & Track', desc: 'Review itemized estimates, approve online, and watch live repair progress.' },
              { step: '04', title: 'Pay, Deliver & History', desc: 'Download A4 PDF invoices, record payment, and get future reminders.' },
            ].map((item) => (
              <div key={item.step} className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-5">
                <span className="text-xs font-extrabold tracking-widest text-[#2563EB]">STEP {item.step}</span>
                <h3 className="mt-2 text-base font-bold text-[#0F172A]">{item.title}</h3>
                <p className="mt-1.5 text-sm text-slate-600">{item.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Platform Features */}
      <section id="features" className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <h2 className="text-center text-3xl font-bold tracking-tight text-[#0F172A]">Built for Every Workshop Role</h2>
        <div className="mt-10 grid gap-6 md:grid-cols-2 lg:grid-cols-4">
          {[
            { icon: Car, title: 'Customer Portal', desc: 'Vehicles, multi-step booking, live tracking, estimates, PDF invoices, reminders, and feedback.' },
            { icon: ClipboardList, title: 'Service Advisor Desk', desc: 'Confirmations, check-in, job cards with QR codes, estimate revisions, QC, and billing.' },
            { icon: Wrench, title: 'Mechanic Workspace', desc: 'Assigned jobs, mandatory checklists, spare-parts requests/returns, and availability status.' },
            { icon: ShieldCheck, title: 'Admin Command Center', desc: 'Staff provisioning, inventory ledger, low-stock alerts, analytics, audit logs, and CSV exports.' },
          ].map((f) => (
            <div key={f.title} className="card p-6">
              <div className="mb-3 inline-flex rounded-xl bg-blue-50 p-2.5 text-[#2563EB]">
                <f.icon className="h-5 w-5" />
              </div>
              <h3 className="text-base font-bold text-[#0F172A]">{f.title}</h3>
              <p className="mt-2 text-sm text-slate-600">{f.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Live Tracking Section */}
      <section id="tracking" className="bg-[#0F172A] py-16 text-white">
        <div className="mx-auto grid max-w-7xl gap-8 px-4 sm:px-6 lg:grid-cols-2 lg:items-center lg:px-8">
          <div>
            <div className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/20 px-3 py-1 text-xs font-semibold text-emerald-300">
              <BellRing className="h-3.5 w-3.5" /> Spring WebSocket + STOMP
            </div>
            <h2 className="mt-4 text-3xl font-bold tracking-tight">Authenticated Real-Time Service Tracking</h2>
            <p className="mt-3 text-sm text-slate-300 leading-relaxed">
              Every status transition is validated by our backend state machine, persisted in MySQL with full history,
              and published strictly to authorized WebSocket subscribers — with automatic reconnect and REST fallback.
            </p>
            <ul className="mt-5 space-y-2 text-sm text-slate-200">
              <li className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400" /> Strict workflow state transitions</li>
              <li className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400" /> Per-user authorization on STOMP topics</li>
              <li className="flex items-center gap-2"><CheckCircle2 className="h-4 w-4 text-emerald-400" /> Persistent in-app notifications & history</li>
            </ul>
          </div>
          <div className="rounded-2xl border border-slate-700 bg-slate-800 p-6">
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-400">Role Access Quick Entry</p>
            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              {[
                { label: 'Customer Portal', role: 'CUSTOMER' },
                { label: 'Service Advisor', role: 'SERVICE_ADVISOR' },
                { label: 'Mechanic Workspace', role: 'MECHANIC' },
                { label: 'Administrator', role: 'ADMIN' },
              ].map((entry) => (
                <Link
                  key={entry.role}
                  to={`/login?role=${entry.role}`}
                  className="rounded-xl border border-slate-700 bg-slate-900/70 p-4 text-sm font-semibold text-white transition hover:border-blue-500 hover:bg-slate-900"
                >
                  {entry.label} →
                </Link>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer id="contact" className="border-t border-slate-200 bg-white">
        <div className="mx-auto grid max-w-7xl gap-8 px-4 py-10 sm:px-6 md:grid-cols-3 lg:px-8 text-sm text-slate-600">
          <div>
            <p className="text-base font-extrabold text-[#0F172A]">AutoCare360</p>
            <p className="mt-2">120 Automotive Tech Park, Bengaluru, KA 560001</p>
            <p className="mt-1">Operating Hours: 09:00 AM – 06:00 PM</p>
          </div>
          <div>
            <p className="font-semibold text-[#0F172A]">Contact</p>
            <p className="mt-2">Phone: +91 80 4000 3600</p>
            <p className="mt-1">Email: support@autocare360.example</p>
          </div>
          <div>
            <p className="font-semibold text-[#0F172A]">Academic Project</p>
            <p className="mt-2">Vehicle Service and Maintenance Management System</p>
            <p className="mt-1 text-xs text-slate-400">Spring Boot 3 · React 18 · TypeScript · MySQL 8</p>
          </div>
        </div>
      </footer>
    </div>
  );
}
