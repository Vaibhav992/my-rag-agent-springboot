import { MotionConfig } from 'motion/react'
import { lazy, Suspense, useEffect, type ComponentType } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router'
import { AuthProvider } from '@/lib/auth'
import { HomePage } from '@/pages/home'

function authPage(pick: (pages: typeof import('@/pages/auth')) => ComponentType) {
  return lazy(() => import('@/pages/auth').then((pages) => ({ default: pick(pages) })))
}

const LoginPage = authPage((pages) => pages.LoginPage)
const AdminLoginPage = authPage((pages) => pages.AdminLoginPage)
const RegisterPage = authPage((pages) => pages.RegisterPage)
const VerifyEmailPage = authPage((pages) => pages.VerifyEmailPage)
const ForgotPasswordPage = authPage((pages) => pages.ForgotPasswordPage)
const ResetPasswordPage = authPage((pages) => pages.ResetPasswordPage)
const OAuthSuccessPage = authPage((pages) => pages.OAuthSuccessPage)
const AppShell = lazy(() => import('@/components/app-shell').then((shell) => ({ default: shell.AppShell })))
const DocumentsPage = lazy(() => import('@/pages/documents').then((page) => ({ default: page.DocumentsPage })))
const ChatPage = lazy(() => import('@/pages/chat').then((page) => ({ default: page.ChatPage })))
const AgentPage = lazy(() => import('@/pages/agent').then((page) => ({ default: page.AgentPage })))
const BillingPage = lazy(() => import('@/pages/billing').then((page) => ({ default: page.BillingPage })))
const AdminPage = lazy(() => import('@/pages/admin').then((page) => ({ default: page.AdminPage })))

function ScrollToTop() {
  const { pathname } = useLocation()

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  return null
}

export function App() {
  return (
    <MotionConfig reducedMotion="user">
      <BrowserRouter>
        <ScrollToTop />
        <AuthProvider>
          <Suspense fallback={<div className="min-h-dvh" />}>
            <Routes>
              <Route path="/" element={<HomePage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/admin" element={<AdminPage />} />
              <Route path="/admin/login" element={<AdminLoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/verify-email" element={<VerifyEmailPage />} />
              <Route path="/forgot-password" element={<ForgotPasswordPage />} />
              <Route path="/reset-password" element={<ResetPasswordPage />} />
              <Route path="/oauth/success" element={<OAuthSuccessPage />} />
              <Route path="/app" element={<AppShell />}>
                <Route index element={<Navigate to="documents" replace />} />
                <Route path="documents" element={<DocumentsPage />} />
                <Route path="chats/:chatId?" element={<ChatPage />} />
                <Route path="agent/:runId?" element={<AgentPage />} />
                <Route path="billing" element={<BillingPage />} />
              </Route>
              <Route path="/billing/success" element={<Navigate to="/app/billing?checkout=success" replace />} />
              <Route path="/billing/cancelled" element={<Navigate to="/app/billing?checkout=cancelled" replace />} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </Suspense>
        </AuthProvider>
      </BrowserRouter>
    </MotionConfig>
  )
}
