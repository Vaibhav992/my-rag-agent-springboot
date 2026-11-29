import { useEffect } from 'react'
import { useLocation } from 'react-router'
import { SiteFooter, SiteHeader } from '@/components/layout'
import { CallToAction, Faq, Pricing } from '@/sections/closing'
import { Hero } from '@/sections/hero'
import { Agent, Citations, Confidence, Features } from '@/sections/product'
import { HowItWorks, Problem } from '@/sections/story'
import { LiveProgress, Security, UseCases } from '@/sections/trust'

export function HomePage() {
  const { hash } = useLocation()

  useEffect(() => {
    if (hash) document.getElementById(hash.slice(1))?.scrollIntoView()
  }, [hash])

  return (
    <>
      <SiteHeader />
      <main id="main">
        <Hero />
        <Problem />
        <HowItWorks />
        <Features />
        <Citations />
        <Confidence />
        <Agent />
        <LiveProgress />
        <Security />
        <UseCases />
        <Pricing />
        <Faq />
        <CallToAction />
      </main>
      <SiteFooter />
    </>
  )
}
