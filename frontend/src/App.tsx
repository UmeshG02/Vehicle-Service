import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import {
  Activity,
  BarChart3,
  Bell,
  BellRing,
  CalendarCheck,
  Car,
  ClipboardList,
  FileText,
  History,
  LayoutDashboard,
  Package,
  ScrollText,
  Settings,
  Star,
  User,
  Users,
  Wrench,
} from 'lucide-react';
import { AuthProvider, roleHomePath, useAuth } from './context/AuthContext';
import { RealtimeProvider } from './context/RealtimeContext';
import { DashboardLayout, type NavItem } from './layouts/DashboardLayout';
import { LoadingScreen } from './components/ui';
import type { Role } from './types';

import { LandingPage } from './pages/public/LandingPage';
import { LoginPage } from './pages/auth/LoginPage';
import { RegisterPage } from './pages/auth/RegisterPage';
import { NotificationsPage } from './pages/shared/NotificationsPage';
import { ProfilePage } from './pages/shared/ProfilePage';

import { CustomerOverview } from './pages/customer/CustomerOverview';
import { CustomerVehicles } from './pages/customer/CustomerVehicles';
import { BookServicePage } from './pages/customer/BookServicePage';
import { CustomerAppointments } from './pages/customer/CustomerAppointments';
import { TrackServicePage } from './pages/customer/TrackServicePage';
import { CustomerInvoicesPage, CustomerServiceHistoryPage } from './pages/customer/CustomerInvoicesHistory';
import { CustomerFeedbackPage, CustomerRemindersPage } from './pages/customer/CustomerRemindersFeedback';

import {
  AdvisorAppointmentsPage,
  AdvisorCustomersPage,
  AdvisorOverview,
  AdvisorServiceRequestsPage,
} from './pages/advisor/AdvisorPages';
import { MechanicWorkspacePage, StaffBillingPage } from './pages/mechanic/MechanicAndBillingPages';
import { AdminOverviewPage, AdminReportsPage, AdminSettingsPage } from './pages/admin/AdminDashboardPages';
import {
  AdminAuditLogsPage,
  AdminFeedbackListPage,
  AdminServiceTypesPage,
  AdminUsersPage,
  InventoryManagementPage,
} from './pages/admin/AdminManagementPages';

function ProtectedRoute({ allowedRoles, children }: { allowedRoles: Role[]; children: React.ReactNode }) {
  const { user, loading } = useAuth();
  if (loading) return <LoadingScreen />;
  if (!user) return <Navigate to="/login" replace />;
  if (!allowedRoles.includes(user.role)) return <Navigate to={roleHomePath(user.role)} replace />;
  return <>{children}</>;
}

const customerNav: NavItem[] = [
  { label: 'Overview', to: '/customer', icon: LayoutDashboard, end: true },
  { label: 'My Vehicles', to: '/customer/vehicles', icon: Car },
  { label: 'Book Service', to: '/customer/book', icon: CalendarCheck },
  { label: 'My Appointments', to: '/customer/appointments', icon: ClipboardList },
  { label: 'Track Service', to: '/customer/track', icon: Activity },
  { label: 'Service History', to: '/customer/history', icon: History },
  { label: 'Invoices', to: '/customer/invoices', icon: FileText },
  { label: 'Reminders', to: '/customer/reminders', icon: BellRing },
  { label: 'Notifications', to: '/customer/notifications', icon: Bell },
  { label: 'Feedback', to: '/customer/feedback', icon: Star },
  { label: 'Profile', to: '/customer/profile', icon: User },
];

const advisorNav: NavItem[] = [
  { label: 'Overview', to: '/advisor', icon: LayoutDashboard, end: true },
  { label: 'Appointments & Check-In', to: '/advisor/appointments', icon: CalendarCheck },
  { label: 'Service Requests', to: '/advisor/requests', icon: ClipboardList },
  { label: 'Billing & Payments', to: '/advisor/billing', icon: FileText },
  { label: 'Spare Parts', to: '/advisor/inventory', icon: Package },
  { label: 'Customers', to: '/advisor/customers', icon: Users },
  { label: 'Notifications', to: '/advisor/notifications', icon: Bell },
  { label: 'Profile', to: '/advisor/profile', icon: User },
];

const mechanicNav: NavItem[] = [
  { label: 'Overview', to: '/mechanic', icon: LayoutDashboard, end: true },
  { label: 'Assigned Jobs', to: '/mechanic/assigned', icon: Wrench },
  { label: 'Completed Jobs', to: '/mechanic/completed', icon: History },
  { label: 'Notifications', to: '/mechanic/notifications', icon: Bell },
  { label: 'Profile', to: '/mechanic/profile', icon: User },
];

const adminNav: NavItem[] = [
  { label: 'Overview', to: '/admin', icon: LayoutDashboard, end: true },
  { label: 'Customers', to: '/admin/customers', icon: Users },
  { label: 'Staff Management', to: '/admin/staff', icon: User },
  { label: 'Mechanics', to: '/admin/mechanics', icon: Wrench },
  { label: 'Appointments', to: '/admin/appointments', icon: CalendarCheck },
  { label: 'Service Requests', to: '/admin/requests', icon: ClipboardList },
  { label: 'Service Types', to: '/admin/service-types', icon: Settings },
  { label: 'Spare Parts Inventory', to: '/admin/inventory', icon: Package },
  { label: 'Billing & Payments', to: '/admin/billing', icon: FileText },
  { label: 'Reminders', to: '/admin/reminders', icon: BellRing },
  { label: 'Feedback', to: '/admin/feedback', icon: Star },
  { label: 'Reports & Analytics', to: '/admin/reports', icon: BarChart3 },
  { label: 'Audit Logs', to: '/admin/audit-logs', icon: ScrollText },
  { label: 'Settings', to: '/admin/settings', icon: Settings },
  { label: 'Notifications', to: '/admin/notifications', icon: Bell },
];

export default function App() {
  return (
    <AuthProvider>
      <RealtimeProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<LandingPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            {/* Customer Portal */}
            <Route
              path="/customer"
              element={
                <ProtectedRoute allowedRoles={['CUSTOMER']}>
                  <DashboardLayout
                    portalTitle="Customer Portal"
                    navItems={customerNav}
                    notificationsPath="/customer/notifications"
                    profilePath="/customer/profile"
                  />
                </ProtectedRoute>
              }
            >
              <Route index element={<CustomerOverview />} />
              <Route path="vehicles" element={<CustomerVehicles />} />
              <Route path="book" element={<BookServicePage />} />
              <Route path="appointments" element={<CustomerAppointments />} />
              <Route path="track" element={<TrackServicePage />} />
              <Route path="track/:id" element={<TrackServicePage />} />
              <Route path="history" element={<CustomerServiceHistoryPage />} />
              <Route path="invoices" element={<CustomerInvoicesPage />} />
              <Route path="reminders" element={<CustomerRemindersPage />} />
              <Route path="notifications" element={<NotificationsPage />} />
              <Route path="feedback" element={<CustomerFeedbackPage />} />
              <Route path="profile" element={<ProfilePage />} />
            </Route>

            {/* Service Advisor Portal */}
            <Route
              path="/advisor"
              element={
                <ProtectedRoute allowedRoles={['SERVICE_ADVISOR', 'ADMIN']}>
                  <DashboardLayout
                    portalTitle="Service Advisor"
                    navItems={advisorNav}
                    notificationsPath="/advisor/notifications"
                    profilePath="/advisor/profile"
                  />
                </ProtectedRoute>
              }
            >
              <Route index element={<AdvisorOverview />} />
              <Route path="appointments" element={<AdvisorAppointmentsPage />} />
              <Route path="requests" element={<AdvisorServiceRequestsPage />} />
              <Route path="billing" element={<StaffBillingPage />} />
              <Route path="inventory" element={<InventoryManagementPage />} />
              <Route path="customers" element={<AdvisorCustomersPage />} />
              <Route path="notifications" element={<NotificationsPage />} />
              <Route path="profile" element={<ProfilePage />} />
            </Route>

            {/* Mechanic Portal */}
            <Route
              path="/mechanic"
              element={
                <ProtectedRoute allowedRoles={['MECHANIC', 'ADMIN']}>
                  <DashboardLayout
                    portalTitle="Mechanic Workspace"
                    navItems={mechanicNav}
                    notificationsPath="/mechanic/notifications"
                    profilePath="/mechanic/profile"
                  />
                </ProtectedRoute>
              }
            >
              <Route index element={<MechanicWorkspacePage mode="overview" />} />
              <Route path="assigned" element={<MechanicWorkspacePage mode="assigned" />} />
              <Route path="completed" element={<MechanicWorkspacePage mode="completed" />} />
              <Route path="notifications" element={<NotificationsPage />} />
              <Route path="profile" element={<ProfilePage />} />
            </Route>

            {/* Admin Portal */}
            <Route
              path="/admin"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <DashboardLayout
                    portalTitle="Administrator"
                    navItems={adminNav}
                    notificationsPath="/admin/notifications"
                    profilePath="/admin/settings"
                  />
                </ProtectedRoute>
              }
            >
              <Route index element={<AdminOverviewPage />} />
              <Route path="customers" element={<AdminUsersPage roleFilter="CUSTOMER" />} />
              <Route path="staff" element={<AdminUsersPage />} />
              <Route path="mechanics" element={<AdminUsersPage roleFilter="MECHANIC" />} />
              <Route path="appointments" element={<AdvisorAppointmentsPage />} />
              <Route path="requests" element={<AdvisorServiceRequestsPage />} />
              <Route path="service-types" element={<AdminServiceTypesPage />} />
              <Route path="inventory" element={<InventoryManagementPage />} />
              <Route path="billing" element={<StaffBillingPage />} />
              <Route path="reminders" element={<CustomerRemindersPage />} />
              <Route path="feedback" element={<AdminFeedbackListPage />} />
              <Route path="reports" element={<AdminReportsPage />} />
              <Route path="audit-logs" element={<AdminAuditLogsPage />} />
              <Route path="settings" element={<AdminSettingsPage />} />
              <Route path="notifications" element={<NotificationsPage />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </RealtimeProvider>
    </AuthProvider>
  );
}
