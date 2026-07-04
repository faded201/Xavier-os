// XAVIER Formula Genesis v3.0 - Supplier Intelligence Network
// Omnivision Architecture - All Rights Reserved

import type { Supplier, Product } from '@/types/xavier';

export const SUPPLIERS: Supplier[] = [
  {
    id: 'sup-1',
    name: 'Maori Artisan Collective',
    type: 'artisan',
    region: 'Aotearoa (New Zealand)',
    culturalAffiliation: 'Ngāi Tahu / Ngāti Porou',
    qualityScore: 9.4,
    sustainabilityScore: 9.6,
    ethicalCertifications: ['Fair Trade', 'Indigenous-Owned', 'Carbon Neutral'],
    responseTime: 2,
    returnRate: 0.02,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Australia', minDays: 3, maxDays: 7, cost: { amount: 12, currency: 'USD' } },
      { region: 'New Zealand', minDays: 1, maxDays: 3, cost: { amount: 8, currency: 'USD' } },
      { region: 'Pacific Islands', minDays: 5, maxDays: 10, cost: { amount: 18, currency: 'USD' } },
      { region: 'North America', minDays: 7, maxDays: 14, cost: { amount: 25, currency: 'USD' } },
      { region: 'Europe', minDays: 10, maxDays: 18, cost: { amount: 30, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-2',
    name: 'Outback Indigenous Crafts',
    type: 'artisan',
    region: 'Australia',
    culturalAffiliation: 'Arrernte / Yolngu',
    qualityScore: 9.2,
    sustainabilityScore: 9.4,
    ethicalCertifications: ['Indigenous-Owned', 'Eco-Friendly', 'Handmade'],
    responseTime: 3,
    returnRate: 0.03,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Australia', minDays: 2, maxDays: 5, cost: { amount: 10, currency: 'USD' } },
      { region: 'New Zealand', minDays: 4, maxDays: 8, cost: { amount: 15, currency: 'USD' } },
      { region: 'North America', minDays: 8, maxDays: 15, cost: { amount: 28, currency: 'USD' } },
      { region: 'Europe', minDays: 12, maxDays: 20, cost: { amount: 35, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-3',
    name: 'Pan-Africa Heritage Works',
    type: 'manufacturer',
    region: 'Ghana / Kenya / South Africa',
    culturalAffiliation: 'Akan / Maasai / Zulu',
    qualityScore: 8.9,
    sustainabilityScore: 8.7,
    ethicalCertifications: ['Fair Trade', 'B-Corp', 'Women-Led'],
    responseTime: 4,
    returnRate: 0.04,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Africa', minDays: 3, maxDays: 8, cost: { amount: 10, currency: 'USD' } },
      { region: 'Europe', minDays: 7, maxDays: 12, cost: { amount: 22, currency: 'USD' } },
      { region: 'North America', minDays: 10, maxDays: 16, cost: { amount: 28, currency: 'USD' } },
      { region: 'Australia', minDays: 12, maxDays: 20, cost: { amount: 35, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-4',
    name: 'Pacific Island Creations',
    type: 'artisan',
    region: 'Cook Islands / Samoa / Tonga',
    culturalAffiliation: 'Cook Islands Māori',
    qualityScore: 9.1,
    sustainabilityScore: 9.3,
    ethicalCertifications: ['Island-Owned', 'Ocean-Friendly', 'Handmade'],
    responseTime: 3,
    returnRate: 0.025,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Pacific Islands', minDays: 3, maxDays: 7, cost: { amount: 15, currency: 'USD' } },
      { region: 'Australia', minDays: 5, maxDays: 10, cost: { amount: 18, currency: 'USD' } },
      { region: 'New Zealand', minDays: 4, maxDays: 8, cost: { amount: 16, currency: 'USD' } },
      { region: 'North America', minDays: 10, maxDays: 18, cost: { amount: 32, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-5',
    name: 'Ainu Cultural Preservation Studio',
    type: 'artisan',
    region: 'Hokkaido, Japan',
    culturalAffiliation: 'Ainu',
    qualityScore: 9.5,
    sustainabilityScore: 9.5,
    ethicalCertifications: ['Ainu-Owned', 'Cultural Preservation', 'UNESCO Partner'],
    responseTime: 5,
    returnRate: 0.01,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Japan', minDays: 2, maxDays: 4, cost: { amount: 10, currency: 'USD' } },
      { region: 'Asia', minDays: 5, maxDays: 10, cost: { amount: 18, currency: 'USD' } },
      { region: 'North America', minDays: 8, maxDays: 14, cost: { amount: 25, currency: 'USD' } },
      { region: 'Europe', minDays: 10, maxDays: 16, cost: { amount: 28, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-6',
    name: 'Zimbabwe Stone & Textile Arts',
    type: 'artisan',
    region: 'Zimbabwe',
    culturalAffiliation: 'Shona / Ndebele',
    qualityScore: 9.0,
    sustainabilityScore: 8.8,
    ethicalCertifications: ['Fair Trade', 'Artisan-Direct', 'Community-Owned'],
    responseTime: 4,
    returnRate: 0.035,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Africa', minDays: 3, maxDays: 7, cost: { amount: 8, currency: 'USD' } },
      { region: 'Europe', minDays: 8, maxDays: 14, cost: { amount: 24, currency: 'USD' } },
      { region: 'North America', minDays: 10, maxDays: 18, cost: { amount: 30, currency: 'USD' } },
      { region: 'Australia', minDays: 14, maxDays: 22, cost: { amount: 38, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-7',
    name: 'XAVIER Laser Engraving Pro',
    type: 'print-on-demand',
    region: 'Global Network',
    qualityScore: 9.6,
    sustainabilityScore: 8.5,
    ethicalCertifications: ['ISO 9001', 'Eco-Friendly Materials', 'On-Demand Production'],
    responseTime: 1,
    returnRate: 0.015,
    blockchainVerified: true,
    status: 'active',
    apiEndpoint: 'https://api.xavier-laser.omnivision/v2',
    products: [],
    shippingTimes: [
      { region: 'North America', minDays: 3, maxDays: 7, cost: { amount: 12, currency: 'USD' } },
      { region: 'Europe', minDays: 4, maxDays: 8, cost: { amount: 14, currency: 'USD' } },
      { region: 'Australia', minDays: 5, maxDays: 10, cost: { amount: 16, currency: 'USD' } },
      { region: 'Asia', minDays: 4, maxDays: 9, cost: { amount: 14, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-8',
    name: 'Sovereign Print Network',
    type: 'print-on-demand',
    region: 'Global Network',
    qualityScore: 9.3,
    sustainabilityScore: 9.0,
    ethicalCertifications: ['Carbon Neutral', 'Zero Waste', 'On-Demand Production'],
    responseTime: 1,
    returnRate: 0.02,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'North America', minDays: 2, maxDays: 5, cost: { amount: 8, currency: 'USD' } },
      { region: 'Europe', minDays: 3, maxDays: 6, cost: { amount: 10, currency: 'USD' } },
      { region: 'Australia', minDays: 4, maxDays: 8, cost: { amount: 12, currency: 'USD' } },
      { region: 'Asia', minDays: 3, maxDays: 7, cost: { amount: 10, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-9',
    name: 'Heritage NFT Foundry',
    type: 'manufacturer',
    region: 'Blockchain / Global',
    qualityScore: 9.7,
    sustainabilityScore: 9.8,
    ethicalCertifications: ['Blockchain Verified', 'Smart Contract Audited', 'DAO Governed'],
    responseTime: 0,
    returnRate: 0,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Global', minDays: 0, maxDays: 0, cost: { amount: 0, currency: 'USD' } }
    ]
  },
  {
    id: 'sup-10',
    name: 'Community Maker Network',
    type: 'artisan',
    region: 'Local Hub Model',
    culturalAffiliation: 'Various Indigenous',
    qualityScore: 9.0,
    sustainabilityScore: 9.7,
    ethicalCertifications: ['Community-Owned', 'Local Production', 'Circular Economy'],
    responseTime: 2,
    returnRate: 0.01,
    blockchainVerified: true,
    status: 'active',
    products: [],
    shippingTimes: [
      { region: 'Local', minDays: 0, maxDays: 1, cost: { amount: 0, currency: 'USD' } },
      { region: 'Regional', minDays: 1, maxDays: 3, cost: { amount: 5, currency: 'USD' } }
    ]
  }
];

export const SAMPLE_PRODUCTS: Product[] = [
  {
    id: 'prod-1',
    supplierId: 'sup-1',
    name: 'Hand-Carved Tiki Pendant',
    description: 'Traditional Māori tiki pendant hand-carved from New Zealand greenstone (pounamu) by master artisans.',
    culturalOrigin: 'Māori',
    category: 'jewelry',
    basePrice: { amount: 120, currency: 'USD' },
    retailPrice: { amount: 240, currency: 'USD' },
    margin: 100,
    images: ['/api/products/tiki-pendant.jpg'],
    customizationOptions: [
      { type: 'engraving', options: ['Custom Initials', 'Whakatauki (Proverb)', 'None'], priceModifiers: { 'Custom Initials': 15, 'Whakatauki (Proverb)': 25, 'None': 0 } },
      { type: 'material', options: ['Pounamu (Greenstone)', 'Bone', 'Wood'], priceModifiers: { 'Pounamu (Greenstone)': 0, 'Bone': -20, 'Wood': -40 } }
    ],
    inventory: { available: 25, reserved: 3, reorderPoint: 5, leadTimeDays: 14, lastUpdated: '2024-06-01' },
    quality: { overall: 9.5, materialQuality: 9.8, craftsmanship: 9.6, packaging: 9.0, customerRating: 4.9, reviewCount: 127 },
    sustainability: { carbonFootprint: 2.1, materialSourcing: 'sustainable', laborCertified: true, fairTrade: true, biodegradable: false },
    provenance: {
      sourceArchives: ['Ngāi Tahu Cultural Trust'],
      communityApprovals: [],
      digitizationDate: '2024-01-01',
      custodianOrganization: 'Māori Artisan Collective',
      licenseType: 'community-owned',
      culturalSensitivityFlags: ['sacred-symbol']
    },
    nftOption: true,
    laserEngravingAvailable: true
  },
  {
    id: 'prod-2',
    supplierId: 'sup-2',
    name: 'Aboriginal Dot Painting - Songlines',
    description: 'Authentic Aboriginal dot painting depicting songlines, created by Arrernte artists using traditional natural pigments.',
    culturalOrigin: 'Arrernte',
    category: 'art',
    basePrice: { amount: 350, currency: 'USD' },
    retailPrice: { amount: 700, currency: 'USD' },
    margin: 100,
    images: ['/api/products/dot-painting.jpg'],
    customizationOptions: [
      { type: 'size', options: ['Small (30x40cm)', 'Medium (60x80cm)', 'Large (100x120cm)'], priceModifiers: { 'Small (30x40cm)': 0, 'Medium (60x80cm)': 200, 'Large (100x120cm)': 500 } }
    ],
    inventory: { available: 8, reserved: 1, reorderPoint: 2, leadTimeDays: 21, lastUpdated: '2024-06-01' },
    quality: { overall: 9.3, materialQuality: 9.5, craftsmanship: 9.4, packaging: 9.2, customerRating: 4.8, reviewCount: 89 },
    sustainability: { carbonFootprint: 1.8, materialSourcing: 'organic', laborCertified: true, fairTrade: true, biodegradable: true },
    provenance: {
      sourceArchives: ['Arrernte Art Centre'],
      communityApprovals: [],
      digitizationDate: '2024-01-01',
      custodianOrganization: 'Outback Indigenous Crafts',
      licenseType: 'community-owned',
      culturalSensitivityFlags: ['authenticity-verified']
    },
    nftOption: true,
    laserEngravingAvailable: false
  },
  {
    id: 'prod-3',
    supplierId: 'sup-3',
    name: 'Akan Gold-Weight Inspired Pendant',
    description: 'Sterling silver pendant inspired by traditional Akan gold weights, each representing a proverb.',
    culturalOrigin: 'Akan',
    category: 'jewelry',
    basePrice: { amount: 85, currency: 'USD' },
    retailPrice: { amount: 170, currency: 'USD' },
    margin: 100,
    images: ['/api/products/akan-pendant.jpg'],
    customizationOptions: [
      { type: 'pattern', options: ['Sankofa Bird', 'Gye Nyame', 'Dwennimmen'], priceModifiers: { 'Sankofa Bird': 0, 'Gye Nyame': 0, 'Dwennimmen': 0 } },
      { type: 'material', options: ['Sterling Silver', 'Gold-Plated', 'Brass'], priceModifiers: { 'Sterling Silver': 0, 'Gold-Plated': 45, 'Brass': -25 } }
    ],
    inventory: { available: 40, reserved: 5, reorderPoint: 8, leadTimeDays: 10, lastUpdated: '2024-06-01' },
    quality: { overall: 9.0, materialQuality: 9.1, craftsmanship: 9.0, packaging: 8.8, customerRating: 4.7, reviewCount: 156 },
    sustainability: { carbonFootprint: 3.2, materialSourcing: 'recycled', laborCertified: true, fairTrade: true, biodegradable: false },
    provenance: {
      sourceArchives: ['Pan-Africa Heritage Works'],
      communityApprovals: [],
      digitizationDate: '2024-01-01',
      custodianOrganization: 'Pan-Africa Heritage Works',
      licenseType: 'community-owned',
      culturalSensitivityFlags: []
    },
    nftOption: false,
    laserEngravingAvailable: true
  },
  {
    id: 'prod-4',
    supplierId: 'sup-7',
    name: 'Seven Turtles Custom Laser Key',
    description: 'Personalized laser-engraved key featuring the seven turtles (Kayani, Krishjarn, Tane, Kaydence, Kymarni, Teruki, Kandess) with Māori tribal patterns and frangipani motifs.',
    culturalOrigin: 'Māori / Cook Islands',
    category: 'laser-engraved',
    basePrice: { amount: 45, currency: 'USD' },
    retailPrice: { amount: 95, currency: 'USD' },
    margin: 111,
    images: ['/api/products/seven-turtles-key.jpg'],
    customizationOptions: [
      { type: 'engraving', options: ['Family Names', 'Custom Message', 'Dates'], priceModifiers: { 'Family Names': 10, 'Custom Message': 15, 'Dates': 5 } },
      { type: 'material', options: ['Stainless Steel', 'Brass', 'Titanium'], priceModifiers: { 'Stainless Steel': 0, 'Brass': 10, 'Titanium': 30 } }
    ],
    inventory: { available: 100, reserved: 12, reorderPoint: 20, leadTimeDays: 3, lastUpdated: '2024-06-01' },
    quality: { overall: 9.6, materialQuality: 9.5, craftsmanship: 9.8, packaging: 9.4, customerRating: 4.9, reviewCount: 203 },
    sustainability: { carbonFootprint: 0.5, materialSourcing: 'recycled', laborCertified: true, fairTrade: true, biodegradable: false },
    provenance: {
      sourceArchives: ['XAVIER Creative Studios'],
      communityApprovals: [],
      digitizationDate: '2024-01-01',
      custodianOrganization: 'XAVIER Laser Engraving Pro',
      licenseType: 'proprietary',
      culturalSensitivityFlags: []
    },
    nftOption: true,
    laserEngravingAvailable: true
  },
  {
    id: 'prod-5',
    supplierId: 'sup-4',
    name: 'Tivaevae Quilt - Frangipani Pattern',
    description: 'Hand-quilted tivaevae from the Cook Islands featuring frangipani flower patterns, made using traditional Polynesian quilting techniques.',
    culturalOrigin: 'Cook Islands Māori',
    category: 'textiles',
    basePrice: { amount: 280, currency: 'USD' },
    retailPrice: { amount: 560, currency: 'USD' },
    margin: 100,
    images: ['/api/products/tivaevae-frangipani.jpg'],
    customizationOptions: [
      { type: 'color', options: ['Traditional Red/White', 'Ocean Blue/Green', 'Sunset Orange/Pink'], priceModifiers: { 'Traditional Red/White': 0, 'Ocean Blue/Green': 0, 'Sunset Orange/Pink': 0 } },
      { type: 'size', options: ['Wall Hanging (1m)', 'Bed Throw (2m)', 'Full Quilt (2.5m)'], priceModifiers: { 'Wall Hanging (1m)': 0, 'Bed Throw (2m)': 150, 'Full Quilt (2.5m)': 300 } }
    ],
    inventory: { available: 6, reserved: 1, reorderPoint: 1, leadTimeDays: 30, lastUpdated: '2024-06-01' },
    quality: { overall: 9.7, materialQuality: 9.6, craftsmanship: 9.9, packaging: 9.5, customerRating: 5.0, reviewCount: 67 },
    sustainability: { carbonFootprint: 1.2, materialSourcing: 'organic', laborCertified: true, fairTrade: true, biodegradable: true },
    provenance: {
      sourceArchives: ['Cook Islands Cultural Centre'],
      communityApprovals: [],
      digitizationDate: '2024-01-01',
      custodianOrganization: 'Pacific Island Creations',
      licenseType: 'community-owned',
      culturalSensitivityFlags: ['handmade-one-of-a-kind']
    },
    nftOption: true,
    laserEngravingAvailable: false
  }
];

// Attach products to suppliers
SUPPLIERS.forEach(supplier => {
  supplier.products = SAMPLE_PRODUCTS.filter(p => p.supplierId === supplier.id);
});
