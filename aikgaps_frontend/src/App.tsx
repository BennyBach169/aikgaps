import type { ReactElement } from 'react';
import { BrowserRouter, Routes, Route, Navigate, Outlet, useLocation } from 'react-router-dom';
import { UploadDashboard } from './pages/UploadDashboard';
import { ProcessingStatus } from './pages/ProcessingStatus';
import { CardsDashboard } from './pages/CardsDashboard';
import { ConceptDetailPage } from './pages/ConceptDetailPage';
import { Login } from './pages/Login';
import { Signup } from './pages/Signup';
import { Navbar } from './components/Navbar';
import { useAuth } from './context/useAuth';

function ProtectedLayout() {
  const { isAuthenticated } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  return (
    <>
      <Navbar />
      <Outlet />
    </>
  );
}

function PublicOnlyRoute({ children }: { children: ReactElement }) {
  const { isAuthenticated } = useAuth();
  return isAuthenticated ? <Navigate to="/dashboard" replace /> : children;
}

export function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<PublicOnlyRoute><Login /></PublicOnlyRoute>} />
        <Route path="/signup" element={<PublicOnlyRoute><Signup /></PublicOnlyRoute>} />
        <Route element={<ProtectedLayout />}>
          <Route path="/" element={<Navigate to="/upload" replace />} />
          <Route path="/upload" element={<UploadDashboard />} />
          <Route path="/jobs/:jobId" element={<ProcessingStatus />} />
          <Route path="/dashboard" element={<CardsDashboard />} />
          <Route path="/dashboard/:jobId" element={<CardsDashboard />} />
          <Route path="/concepts/:conceptId" element={<ConceptDetailPage />} />
          <Route path="/archived" element={<CardsDashboard archived />} />
          <Route path="*" element={<Navigate to="/upload" replace />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
