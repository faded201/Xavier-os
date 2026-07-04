// XAVIER Formula Genesis v3.0 - Subscription Plans
// Omnivision Architecture - All Rights Reserved

import type { SubscriptionPlan } from '@/types/xavier';

export const SUBSCRIPTION_PLANS: SubscriptionPlan[] = [
  {
    tier: 'seeker',
    name: 'Seeker',
    price: { amount: 0, currency: 'USD' },
    billingPeriod: 'monthly',
    features: [
      { id: 'f1', name: '3 Cultural Stories/Month', description: 'Access to 3 curated stories from any cultural library each month', included: true },
      { id: 'f2', name: 'Basic Biometric Sync', description: 'Heart rate monitoring for story pacing', included: true },
      { id: 'f3', name: 'Limited Cultural Library', description: 'Access to 2 cultural libraries', included: true },
      { id: 'f4', name: 'Community Access', description: 'Join the global XAVIER community', included: true },
      { id: 'f5', name: 'AR Experience (Limited)', description: '1 AR experience per month', included: true, highlight: 'World-First Feature' },
      { id: 'f6', name: 'Funnel Builder', description: 'Basic funnel builder with 1 active funnel', included: false },
      { id: 'f7', name: 'Dropship Automation', description: 'AI-powered dropshipping tools', included: false },
      { id: 'f8', name: 'AI Co-Creator', description: 'AI-assisted content creation', included: false },
      { id: 'f9', name: 'White-Label Rights', description: 'Rebrand and resell XAVIER', included: false },
      { id: 'f10', name: 'Custom AI Training', description: 'Train AI on your cultural content', included: false }
    ],
    limits: {
      storiesPerMonth: 3,
      funnelBuilds: 0,
      dropshipProducts: 0,
      storageGB: 0.5,
      aiGenerations: 5,
      arExperiences: 1,
      teamMembers: 1,
      apiCalls: 100
    }
  },
  {
    tier: 'keeper',
    name: 'Keeper',
    price: { amount: 9.99, currency: 'USD' },
    billingPeriod: 'monthly',
    isPopular: true,
    features: [
      { id: 'f1', name: 'Unlimited Stories', description: 'Unlimited access to all 725+ original books', included: true },
      { id: 'f2', name: 'Full Biometric Sync', description: 'Heart rate, GSR, breathing, and accelerometer sync', included: true, highlight: 'World-First' },
      { id: 'f3', name: 'Full Cultural Library', description: 'Access to all 16 cultural libraries', included: true },
      { id: 'f4', name: 'Community + Forums', description: 'Full community access with creator forums', included: true },
      { id: 'f5', name: 'AR Experiences (Full)', description: 'Unlimited AR experiences', included: true, highlight: 'World-First Feature' },
      { id: 'f6', name: 'Basic Funnel Builder', description: 'Create up to 5 active funnels', included: true, highlight: 'NEW' },
      { id: 'f7', name: 'Dropship Automation', description: 'AI-powered dropshipping tools', included: false },
      { id: 'f8', name: 'AI Co-Creator', description: 'AI-assisted content creation', included: false },
      { id: 'f9', name: 'White-Label Rights', description: 'Rebrand and resell XAVIER', included: false },
      { id: 'f10', name: 'Custom AI Training', description: 'Train AI on your cultural content', included: false }
    ],
    limits: {
      storiesPerMonth: 'unlimited',
      funnelBuilds: 5,
      dropshipProducts: 0,
      storageGB: 5,
      aiGenerations: 50,
      arExperiences: 'unlimited',
      teamMembers: 1,
      apiCalls: 1000
    }
  },
  {
    tier: 'elder',
    name: 'Elder',
    price: { amount: 29.99, currency: 'USD' },
    billingPeriod: 'monthly',
    features: [
      { id: 'f1', name: 'Unlimited Stories', description: 'Unlimited access to all 725+ original books', included: true },
      { id: 'f2', name: 'Full Biometric Resonance', description: 'Complete emotional mapping and predictive engagement', included: true, highlight: 'World-First' },
      { id: 'f3', name: 'Full Cultural Library', description: 'Access to all 16 cultural libraries with elder validator network', included: true },
      { id: 'f4', name: 'Community Leadership', description: 'Community moderator status and elder forums', included: true },
      { id: 'f5', name: 'AR + Biometric AR', description: 'AR scenes that react to your emotional state', included: true, highlight: 'World-First Feature' },
      { id: 'f6', name: 'Advanced Funnel Builder', description: 'Create up to 25 active funnels with biometric optimization', included: true, highlight: 'World-First' },
      { id: 'f7', name: 'Dropship Automation', description: 'Full AI-powered dropshipping with 50 products', included: true, highlight: 'NEW' },
      { id: 'f8', name: 'AI Co-Creator', description: 'AI-assisted writing, art, and music creation', included: true },
      { id: 'f9', name: 'White-Label Rights', description: 'Rebrand and resell XAVIER', included: false },
      { id: 'f10', name: 'Custom AI Training', description: 'Train AI on your cultural content', included: false }
    ],
    limits: {
      storiesPerMonth: 'unlimited',
      funnelBuilds: 25,
      dropshipProducts: 50,
      storageGB: 25,
      aiGenerations: 250,
      arExperiences: 'unlimited',
      teamMembers: 3,
      apiCalls: 10000
    }
  },
  {
    tier: 'sovereign',
    name: 'Sovereign',
    price: { amount: 99.99, currency: 'USD' },
    billingPeriod: 'monthly',
    features: [
      { id: 'f1', name: 'Unlimited Everything', description: 'No limits on any content or feature', included: true },
      { id: 'f2', name: 'Full Biometric Sovereignty', description: 'Zero-cloud biometric mode, data never leaves device', included: true, highlight: 'World-First' },
      { id: 'f3', name: 'Full Cultural Library + Creation', description: 'Access all libraries and create your own', included: true },
      { id: 'f4', name: 'Community Sovereign', description: 'Founding member status and governance voting', included: true },
      { id: 'f5', name: 'AR + Haptic Narrative', description: 'Full immersive AR with haptic story delivery', included: true, highlight: 'World-First Feature' },
      { id: 'f6', name: 'White-Label Funnel SaaS', description: 'Sell funnel builder as your own product', included: true, highlight: 'World-First' },
      { id: 'f7', name: 'Full Dropship Empire', description: 'Unlimited products, suppliers, and automation', included: true },
      { id: 'f8', name: 'AI Co-Creator Pro', description: 'Full AI generation with cultural accuracy validation', included: true },
      { id: 'f9', name: 'White-Label Rights', description: 'Rebrand and resell XAVIER platform', included: true, highlight: 'EXCLUSIVE' },
      { id: 'f10', name: 'Custom AI Training', description: 'Fine-tune AI models on your cultural data', included: true, highlight: 'EXCLUSIVE' }
    ],
    limits: {
      storiesPerMonth: 'unlimited',
      funnelBuilds: 'unlimited',
      dropshipProducts: 'unlimited',
      storageGB: 'unlimited',
      aiGenerations: 'unlimited',
      arExperiences: 'unlimited',
      teamMembers: 25,
      apiCalls: 'unlimited'
    }
  }
];
