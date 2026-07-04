// XAVIER Formula Genesis v3.0 - Core Type System
// Omnivision Architecture - All Rights Reserved

// ============================================================
// CULTURAL CONTENT SYSTEM
// ============================================================

export interface CulturalLibrary {
  id: string;
  name: string;
  indigenousName?: string;
  region: string;
  description: string;
  provenance: ProvenanceRecord;
  contentCategories: ContentCategory[];
  elderValidators: ElderValidator[];
  languageCode: string;
  isActive: boolean;
  launchDate: string;
}

export interface ProvenanceRecord {
  sourceArchives: string[];
  communityApprovals: CommunityApproval[];
  digitizationDate: string;
  custodianOrganization: string;
  licenseType: 'public-domain' | 'community-owned' | 'cc-by-sa' | 'proprietary';
  culturalSensitivityFlags: string[];
}

export interface CommunityApproval {
  elderName: string;
  tribalAffiliation: string;
  approvalDate: string;
  cryptographicSignature: string;
  scope: string[];
}

export interface ElderValidator {
  id: string;
  name: string;
  tribalAffiliation: string;
  expertise: string[];
  cryptographicKey: string;
  verifiedDate: string;
}

export interface ContentCategory {
  id: string;
  name: string;
  description: string;
  contentCount: number;
  parentId?: string;
}

// ============================================================
// BOOK / CONTENT SYSTEM
// ============================================================

export interface Book {
  id: string;
  title: string;
  subtitle?: string;
  author: string;
  coAuthors?: string[];
  culturalLibraryId: string;
  genre: BookGenre;
  subGenres: string[];
  description: string;
  coverImage?: string;
  culturalOrigin: string;
  provenance: ProvenanceRecord;
  chapters: Chapter[];
  wordCount: number;
  readingTimeMinutes: number;
  language: string;
  translations: Translation[];
  audioBook?: AudioBook;
  arExperience?: ARExperience;
  biometricOptimized: boolean;
  resonanceScore: number;
  ageRating: 'all-ages' | 'teen' | 'mature' | 'elder';
  publicationDate: string;
  version: string;
  isbn?: string;
  price: Price;
  tags: string[];
  themes: string[];
  characters?: Character[];
}

export type BookGenre = 
  | 'mythology'
  | 'epic-poetry'
  | 'spiritual'
  | 'historical-fiction'
  | 'educational'
  | 'children'
  | 'romance'
  | 'adventure'
  | 'horror'
  | 'science-fiction'
  | 'fantasy'
  | 'manga'
  | 'vampire-lore'
  | 'african'
  | 'aboriginal'
  | 'maori'
  | 'cook-islands'
  | ' RRPM'
  | 'general-fiction';

export interface Chapter {
  id: string;
  number: number;
  title: string;
  content: string;
  summary: string;
  readingTimeMinutes: number;
  emotionalArc: EmotionalArcPoint[];
  arTriggers?: ARTrigger[];
  audioNarration?: string;
}

export interface EmotionalArcPoint {
  position: number; // 0-1 progress through chapter
  emotion: Emotion;
  intensity: number; // 0-10
  biometricTarget?: BiometricTarget;
}

export type Emotion = 
  | 'wonder' | 'terror' | 'joy' | 'sorrow' | 'awe' 
  | 'longing' | 'triumph' | 'loss' | 'love' | 'fury'
  | 'peace' | 'tension' | 'mystery' | 'reverence'
  | 'horror' | 'dread' | 'pain' | 'pride' | 'hope'
  | 'belonging' | 'contentment' | 'journey' | 'complexity'
  | 'ecstasy' | 'respect' | 'hunger' | 'satisfaction'
  | 'creativity' | 'confusion' | 'beauty' | 'worry'
  | 'determination' | 'gratitude' | 'loneliness' | 'magic'
  | 'purity' | 'laughter' | 'friendship' | 'greed'
  | 'realization' | 'suspicion' | 'fall' | 'chaos'
  | 'understanding' | 'anger' | 'disgust' | 'trust'
  | 'anticipation' | 'excitement' | 'calm' | 'disgust'
  | 'surprise' | 'shame' | 'guilt' | 'envy'
  | 'compassion' | 'forgiveness' | 'liberation'
  | 'nostalgia' | 'serenity' | 'empowerment';

export interface ARTrigger {
  id: string;
  position: number;
  scene: string;
  objects: ARObject[];
  spatialAudio?: string;
}

export interface ARObject {
  id: string;
  type: 'character' | 'artifact' | 'environment' | 'effect';
  modelUrl: string;
  position: [number, number, number];
  scale: [number, number, number];
  animation?: string;
}

export interface Translation {
  languageCode: string;
  languageName: string;
  title: string;
  translator: string;
  translatorCommunity?: string;
  accuracyScore: number;
  culturalNuancePreservation: number;
}

export interface AudioBook {
  narrator: string;
  narratorCommunity?: string;
  durationMinutes: number;
  sampleUrl?: string;
  fullAudioUrl?: string;
  chapterTimestamps: { chapterId: string; startSeconds: number }[];
}

export interface ARExperience {
  enabled: boolean;
  scenes: ARScene[];
  estimatedDurationMinutes: number;
  requiredSpace: 'small' | 'medium' | 'large';
}

export interface ARScene {
  id: string;
  name: string;
  description: string;
  environment: string;
  characters: ARCharacter[];
  userInteractions: UserInteraction[];
}

export interface ARCharacter {
  id: string;
  name: string;
  model: string;
  animations: string[];
  dialogLines: DialogLine[];
}

export interface DialogLine {
  text: string;
  emotion: string;
  triggerCondition: string;
}

export interface UserInteraction {
  type: 'voice' | 'gesture' | 'touch' | 'gaze';
  trigger: string;
  response: string;
}

export interface Character {
  name: string;
  role: 'protagonist' | 'antagonist' | 'mentor' | 'trickster' | 'spirit' | 'companion';
  description: string;
  culturalSignificance: string;
  arcs: string[];
}

// ============================================================
// VAULT / SUBSCRIPTION SYSTEM
// ============================================================

export type SubscriptionTier = 'seeker' | 'keeper' | 'elder' | 'sovereign';

export interface SubscriptionPlan {
  tier: SubscriptionTier;
  name: string;
  price: Price;
  billingPeriod: 'monthly' | 'annually';
  features: Feature[];
  limits: Limits;
  isPopular?: boolean;
}

export interface Price {
  amount: number;
  currency: string;
  cryptoEquivalent?: CryptoPrice;
}

export interface CryptoPrice {
  eth: number;
  matic: number;
  btc: number;
}

export interface Feature {
  id: string;
  name: string;
  description: string;
  included: boolean;
  highlight?: string;
}

export interface Limits {
  storiesPerMonth: number | 'unlimited';
  funnelBuilds: number | 'unlimited';
  dropshipProducts: number | 'unlimited';
  storageGB: number | 'unlimited';
  aiGenerations: number | 'unlimited';
  arExperiences: number | 'unlimited';
  teamMembers: number;
  apiCalls: number | 'unlimited';
}

export interface UserVault {
  userId: string;
  subscriptionTier: SubscriptionTier;
  subscriptionExpiry: string;
  downloadedBooks: string[]; // book IDs
  bookmarks: Bookmark[];
  notes: Note[];
  readingProgress: ReadingProgress[];
  arExperiencesCompleted: string[];
  culturalTokens: CulturalToken[];
  revenueShare: RevenueShare;
}

export interface Bookmark {
  bookId: string;
  chapterId: string;
  position: number;
  note?: string;
  createdAt: string;
}

export interface Note {
  id: string;
  bookId: string;
  chapterId: string;
  position: number;
  text: string;
  isPrivate: boolean;
  communityShared: boolean;
  createdAt: string;
}

export interface ReadingProgress {
  bookId: string;
  currentChapter: string;
  position: number;
  percentComplete: number;
  lastReadAt: string;
  resonanceScore: number;
}

export interface CulturalToken {
  id: string;
  bookId: string;
  type: 'heritage-nft' | 'collectible' | 'elder-signed' | 'limited-edition';
  tokenStandard: 'ERC-721' | 'ERC-1155';
  contractAddress: string;
  tokenId: string;
  acquiredAt: string;
  provenance: string[];
}

export interface RevenueShare {
  totalEarned: Price;
  pendingPayout: Price;
  lifetimeSales: number;
  culturalHeritageContribution: Price;
}

// ============================================================
// BIOMETRIC RESONANCE SYSTEM
// ============================================================

export interface BiometricProfile {
  userId: string;
  baselineHeartRate: number;
  heartRateVariability: number;
  gsrBaseline: number;
  accelerometerPattern: string;
  breathingPattern: string;
  resonanceHistory: ResonanceSession[];
  emotionalMap: EmotionalMapping;
  privacyMode: 'full-local' | 'anonymized-cloud' | 'disabled';
}

export interface ResonanceSession {
  id: string;
  bookId: string;
  chapterId: string;
  startTime: string;
  endTime: string;
  heartRateData: DataPoint[];
  gsrData: DataPoint[];
  accelerometerData: DataPoint[];
  emotionalStates: EmotionalState[];
  resonanceScore: number; // 0-100
  pacingAdjustments: PacingAdjustment[];
  storyBranchTaken?: string;
}

export interface DataPoint {
  timestamp: number;
  value: number;
}

export interface EmotionalState {
  timestamp: number;
  emotion: Emotion;
  confidence: number;
  intensity: number;
}

export interface PacingAdjustment {
  timestamp: number;
  originalPacing: number;
  adjustedPacing: number;
  trigger: string;
}

export interface EmotionalMapping {
  dominantEmotions: { emotion: Emotion; frequency: number }[];
  resonanceTriggers: string[];
  disengagementPredictors: string[];
  optimalReadingTimes: string[];
  storyPreferences: string[];
}

export interface BiometricTarget {
  metric: 'heart-rate' | 'gsr' | 'breathing' | 'accelerometer';
  targetRange: [number, number];
  duration: number;
}

// ============================================================
// QUANTUM FUNNEL ENGINE
// ============================================================

export interface Funnel {
  id: string;
  name: string;
  description: string;
  creatorId: string;
  culturalLibraryId?: string;
  category: FunnelCategory;
  status: 'draft' | 'testing' | 'live' | 'paused' | 'archived';
  stages: FunnelStage[];
  biometricEnabled: boolean;
  culturalMode: boolean;
  aiOptimized: boolean;
  resonanceGate: ResonanceGate;
  analytics: FunnelAnalytics;
  createdAt: string;
  updatedAt: string;
  version: string;
}

export type FunnelCategory = 
  | 'commerce' 
  | 'storytelling' 
  | 'education' 
  | 'community' 
  | 'cultural-preservation'
  | 'fundraising';

export interface FunnelStage {
  id: string;
  name: string;
  type: FunnelStageType;
  order: number;
  content: StageContent;
  biometricTriggers?: BiometricTrigger[];
  branchingLogic?: BranchingLogic;
  conversionTarget: number; // percentage
  actualConversion: number;
}

export type FunnelStageType = 
  | 'resonance-gate'
  | 'story-bridge' 
  | 'mirror-moment' 
  | 'integration-point'
  | 'echo-chamber'
  | 'awareness'
  | 'interest'
  | 'desire'
  | 'action'
  | 'retention';

export interface StageContent {
  headline: string;
  body: string;
  mediaUrls: string[];
  ctaText: string;
  ctaAction: string;
  culturalElements?: CulturalElement[];
  arExperience?: string;
}

export interface CulturalElement {
  type: 'myth-fragment' | 'symbol' | 'proverb' | 'song' | 'dance' | 'art';
  content: string;
  attribution: string;
  communityApproved: boolean;
}

export interface BiometricTrigger {
  condition: BiometricCondition;
  action: TriggerAction;
}

export interface BiometricCondition {
  metric: 'heart-rate' | 'gsr' | 'breathing' | 'resonance-score';
  operator: '>' | '<' | '==' | 'between';
  value: number | [number, number];
}

export interface TriggerAction {
  type: 'adjust-pacing' | 'change-content' | 'offer-ar' | 'trigger-haptic' | 'branch-story';
  parameters: Record<string, unknown>;
}

export interface BranchingLogic {
  condition: string;
  trueBranch: string;
  falseBranch: string;
}

export interface ResonanceGate {
  enabled: boolean;
  requiredScore: number;
  calibrationDuration: number; // seconds
  fallbackContent: string;
}

export interface FunnelAnalytics {
  totalVisitors: number;
  resonanceCompletions: number;
  stageConversions: { stageId: string; rate: number }[];
  avgResonanceScore: number;
  biometricInsights: BiometricInsight[];
  culturalVelocity: number;
  sovereigntyScore: number;
  predictedLTV: number;
}

export interface BiometricInsight {
  metric: string;
  correlation: number;
  insight: string;
  recommendation: string;
}

// ============================================================
// DROPSHIP FUSION ENGINE
// ============================================================

export interface Supplier {
  id: string;
  name: string;
  type: 'manufacturer' | 'artisan' | 'wholesaler' | 'print-on-demand';
  region: string;
  culturalAffiliation?: string;
  products: Product[];
  shippingTimes: ShippingTime[];
  qualityScore: number;
  sustainabilityScore: number;
  ethicalCertifications: string[];
  responseTime: number;
  returnRate: number;
  apiEndpoint?: string;
  status: 'active' | 'pending' | 'suspended';
  blockchainVerified: boolean;
}

export interface Product {
  id: string;
  supplierId: string;
  name: string;
  description: string;
  culturalOrigin?: string;
  category: ProductCategory;
  basePrice: Price;
  retailPrice: Price;
  margin: number;
  images: string[];
  arModel?: string;
  customizationOptions: CustomizationOption[];
  inventory: Inventory;
  quality: QualityMetrics;
  sustainability: SustainabilityMetrics;
  provenance: ProvenanceRecord;
  nftOption: boolean;
  laserEngravingAvailable: boolean;
}

export type ProductCategory = 
  | 'jewelry' | 'clothing' | 'art' | 'home-decor' | 'books'
  | 'music' | 'digital' | 'laser-engraved' | 'artifacts'
  | 'textiles' | 'instruments' | 'wellness';

export interface CustomizationOption {
  type: 'engraving' | 'color' | 'size' | 'pattern' | 'material';
  options: string[];
  priceModifiers: Record<string, number>;
}

export interface Inventory {
  available: number;
  reserved: number;
  reorderPoint: number;
  leadTimeDays: number;
  lastUpdated: string;
}

export interface QualityMetrics {
  overall: number;
  materialQuality: number;
  craftsmanship: number;
  packaging: number;
  customerRating: number;
  reviewCount: number;
}

export interface SustainabilityMetrics {
  carbonFootprint: number;
  materialSourcing: 'recycled' | 'sustainable' | 'organic' | 'traditional' | 'conventional';
  laborCertified: boolean;
  fairTrade: boolean;
  biodegradable: boolean;
}

export interface ShippingTime {
  region: string;
  minDays: number;
  maxDays: number;
  cost: Price;
}

export interface DropshipOrder {
  id: string;
  productId: string;
  supplierId: string;
  customerId: string;
  status: DropshipOrderStatus;
  customization: Record<string, string>;
  engraving?: EngravingSpec;
  nftMint?: NFTMintSpec;
  shipping: ShippingDetails;
  pricing: OrderPricing;
  aiOptimization: AIOptimization;
  createdAt: string;
  updatedAt: string;
}

export type DropshipOrderStatus = 
  | 'pending' | 'confirmed' | 'in-production' | 'shipped' 
  | 'in-transit' | 'delivered' | 'returned' | 'disputed';

export interface EngravingSpec {
  text: string;
  font: string;
  position: string;
  culturalPattern?: string;
  previewImage?: string;
}

export interface NFTMintSpec {
  contractAddress: string;
  metadataUri: string;
  tokenStandard: 'ERC-721' | 'ERC-1155';
  provenanceHash: string;
}

export interface ShippingDetails {
  address: Address;
  method: string;
  trackingNumber?: string;
  estimatedDelivery: string;
  geoFencedPickup?: GeoFencedPickup;
}

export interface Address {
  street: string;
  city: string;
  region: string;
  country: string;
  postalCode: string;
}

export interface GeoFencedPickup {
  artisanId: string;
  location: [number, number]; // lat, lng
  availableTimes: string[];
}

export interface OrderPricing {
  productCost: Price;
  shippingCost: Price;
  engravingCost?: Price;
  nftMintCost?: Price;
  platformFee: Price;
  total: Price;
  margin: number;
}

export interface AIOptimization {
  dynamicPricingApplied: boolean;
  originalPrice: Price;
  optimizedPrice: Price;
  optimizationReason: string;
  inventoryPrediction: string;
  qualityScore: number;
}

// ============================================================
// AI AUTOMATION SYSTEM
// ============================================================

export interface AIModel {
  id: string;
  name: string;
  version: string;
  purpose: string;
  parameters: number;
  device: 'on-device' | 'cloud' | 'federated';
  status: 'active' | 'training' | 'deprecated';
  accuracy: number;
  lastTrained: string;
  ethicalAudit: EthicalAudit;
}

export interface EthicalAudit {
  lastAuditDate: string;
  culturalAppropriationScore: number;
  biasScore: number;
  explainabilityScore: number;
  humanInLoopRequired: boolean;
  approvedBy: string[];
  flags: string[];
}

export interface AIAgent {
  id: string;
  name: string;
  type: AIAgentType;
  capabilities: string[];
  autonomyLevel: 'assistant' | 'semi-autonomous' | 'autonomous';
  activeTasks: AITask[];
  completedTasks: number;
  successRate: number;
}

export type AIAgentType = 
  | 'funnel-builder' | 'content-generator' | 'pricing-optimizer'
  | 'supplier-scout' | 'marketing-campaign' | 'customer-service'
  | 'quality-inspector' | 'cultural-validator' | 'ar-generator'
  | 'resonance-calibrator';

export interface AITask {
  id: string;
  description: string;
  status: 'pending' | 'in-progress' | 'completed' | 'failed';
  priority: 'low' | 'medium' | 'high' | 'critical';
  createdAt: string;
  completedAt?: string;
  result?: unknown;
}

// ============================================================
// OMNIVISION MARKETING SYSTEM
// ============================================================

export interface MarketingCampaign {
  id: string;
  name: string;
  objective: CampaignObjective;
  targetAudience: TargetAudience;
  culturalLibraryIds: string[];
  narrativeArc: NarrativeArc;
  channels: MarketingChannel[];
  biometricOptimization: boolean;
  content: CampaignContent[];
  schedule: CampaignSchedule;
  budget: CampaignBudget;
  analytics: CampaignAnalytics;
  status: 'draft' | 'scheduled' | 'running' | 'paused' | 'completed';
  aiGenerated: boolean;
  createdAt: string;
}

export type CampaignObjective = 
  | 'brand-awareness' | 'cultural-preservation' | 'sales' 
  | 'community-building' | 'education' | 'fundraising';

export interface TargetAudience {
  demographics: Demographics;
  psychographics: Psychographics;
  culturalAffinities: string[];
  biometricProfile?: string;
  lookalikeAudience?: string;
}

export interface Demographics {
  ageRange: [number, number];
  genders: string[];
  locations: string[];
  languages: string[];
  incomeRange?: [number, number];
}

export interface Psychographics {
  interests: string[];
  values: string[];
  culturalEngagement: 'passive' | 'curious' | 'active' | 'deep';
  techSavviness: 'basic' | 'moderate' | 'advanced';
}

export interface NarrativeArc {
  theme: string;
  stages: ArcStage[];
  culturalElements: CulturalElement[];
  emotionalJourney: Emotion[];
}

export interface ArcStage {
  name: string;
  content: string;
  channel: string;
  timing: string;
}

export interface MarketingChannel {
  platform: string;
  contentType: string;
  postingSchedule: string[];
  biometricOptimized: boolean;
  metrics: ChannelMetrics;
}

export interface ChannelMetrics {
  rtr: number; // Resonance-Through Rate
  integrationRate: number;
  cpe: number; // Cost Per Emotion
  lrv: number; // Lifetime Resonance Value
}

export interface CampaignContent {
  id: string;
  type: 'story' | 'image' | 'video' | 'audio' | 'ar' | 'interactive';
  content: string;
  culturalAttribution: string;
  biometricTriggers?: BiometricTrigger[];
  variants: ContentVariant[];
}

export interface ContentVariant {
  id: string;
  name: string;
  targeting: string;
  performance: VariantPerformance;
}

export interface VariantPerformance {
  impressions: number;
  resonanceScore: number;
  conversions: number;
  isWinner: boolean;
}

export interface CampaignSchedule {
  startDate: string;
  endDate: string;
  timezone: string;
  postingTimes: string[]; // optimized per user biometric history
}

export interface CampaignBudget {
  total: Price;
  spent: Price;
  allocation: BudgetAllocation[];
  roi: number;
}

export interface BudgetAllocation {
  channel: string;
  amount: Price;
  percentage: number;
}

export interface CampaignAnalytics {
  impressions: number;
  uniqueVisitors: number;
  resonanceSessions: number;
  avgResonanceScore: number;
  conversions: number;
  revenue: Price;
  culturalVelocity: number;
  sovereigntyScore: number;
  generationalFlow: number;
  resonanceHeatmap: ResonanceHeatmapPoint[];
}

export interface ResonanceHeatmapPoint {
  funnelPosition: number;
  emotion: Emotion;
  intensity: number;
  userCount: number;
}

// ============================================================
// BLOCKCHAIN / WEB3 LAYER
// ============================================================

export interface SovereignIdentity {
  did: string;
  walletAddresses: WalletAddress[];
  reputation: ReputationScore;
  zeroKnowledgeProofs: ZKProof[];
  culturalCredentials: CulturalCredential[];
}

export interface WalletAddress {
  blockchain: 'ethereum' | 'polygon' | 'bitcoin' | 'solana';
  address: string;
  isPrimary: boolean;
}

export interface ReputationScore {
  overall: number;
  culturalContribution: number;
  creatorQuality: number;
  communityStanding: number;
  transactionHistory: number;
}

export interface ZKProof {
  type: string;
  proof: string;
  verifiedAt: string;
  verifier: string;
}

export interface CulturalCredential {
  type: 'elder-validation' | 'community-membership' | 'language-fluency' | 'cultural-practitioner';
  issuer: string;
  issuedAt: string;
  expiresAt?: string;
  metadata: Record<string, unknown>;
}

export interface HeritageNFT {
  id: string;
  tokenId: string;
  contractAddress: string;
  standard: 'ERC-721' | 'ERC-1155';
  culturalAsset: string;
  creator: string;
  community: string;
  metadata: NFTMetadata;
  royaltySplits: RoyaltySplit[];
  salesHistory: SaleRecord[];
}

export interface NFTMetadata {
  name: string;
  description: string;
  image: string;
  culturalOrigin: string;
  creationDate: string;
  communityApproval: string;
  provenance: string[];
  attributes: NFTAttribute[];
}

export interface NFTAttribute {
  trait_type: string;
  value: string;
}

export interface RoyaltySplit {
  recipient: string;
  percentage: number;
  recipientType: 'creator' | 'community' | 'platform' | 'heritage-fund';
}

export interface SaleRecord {
  date: string;
  price: Price;
  buyer: string;
  seller: string;
  marketplace: string;
}

export interface CommunityDAO {
  id: string;
  name: string;
  culturalLibraryId: string;
  members: DAOMember[];
  proposals: DAOProposal[];
  treasury: Price;
  governanceRules: GovernanceRules;
}

export interface DAOMember {
  address: string;
  votingPower: number;
  contributions: number;
  role: 'member' | 'elder' | 'guardian';
}

export interface DAOProposal {
  id: string;
  title: string;
  description: string;
  proposer: string;
  status: 'pending' | 'active' | 'passed' | 'rejected' | 'executed';
  votes: Vote[];
  createdAt: string;
  endsAt: string;
}

export interface Vote {
  voter: string;
  support: boolean;
  votingPower: number;
  reason?: string;
}

export interface GovernanceRules {
  quorum: number;
  votingPeriod: number;
  executionDelay: number;
  proposalThreshold: number;
}

// ============================================================
// USER SYSTEM
// ============================================================

export interface XAVIERUser {
  id: string;
  did?: string;
  email?: string;
  displayName: string;
  avatar?: string;
  culturalAffiliations: string[];
  preferredLanguage: string;
  subscriptionTier: SubscriptionTier;
  biometricProfile?: BiometricProfile;
  sovereignIdentity?: SovereignIdentity;
  vault: UserVault;
  preferences: UserPreferences;
  createdAt: string;
  lastActive: string;
  isCreator: boolean;
  isElder: boolean;
  reputation: ReputationScore;
}

export interface UserPreferences {
  privacyMode: 'sovereign' | 'balanced' | 'connected';
  biometricEnabled: boolean;
  arEnabled: boolean;
  notifications: NotificationPreferences;
  reading: ReadingPreferences;
  theme: 'dark' | 'light' | 'cultural';
}

export interface NotificationPreferences {
  culturalEchoes: boolean;
  resonanceAlerts: boolean;
  communityUpdates: boolean;
  marketing: boolean;
  biometricInsights: boolean;
}

export interface ReadingPreferences {
  fontSize: number;
  fontFamily: string;
  lineHeight: number;
  theme: 'dark' | 'light' | 'sepia' | 'cultural';
  autoPacing: boolean;
  biometricSync: boolean;
  arOverlay: boolean;
}

// ============================================================
// ANALYTICS & REPORTING
// ============================================================

export interface OmnivisionDashboard {
  userId: string;
  period: string;
  metrics: KeyMetrics;
  funnels: FunnelSnapshot[];
  campaigns: CampaignSnapshot[];
  culturalImpact: CulturalImpactMetrics;
  sovereignMetrics: SovereignMetrics;
}

export interface KeyMetrics {
  totalUsers: number;
  activeUsers: number;
  resonanceSessions: number;
  avgResonanceScore: number;
  booksConsumed: number;
  storiesCreated: number;
  productsSold: number;
  revenue: Price;
  heritageFundContribution: Price;
}

export interface FunnelSnapshot {
  funnelId: string;
  name: string;
  visitors: number;
  conversions: number;
  resonanceRate: number;
  trend: 'up' | 'down' | 'stable';
}

export interface CampaignSnapshot {
  campaignId: string;
  name: string;
  status: string;
  spend: Price;
  rtr: number;
  roi: number;
}

export interface CulturalImpactMetrics {
  librariesPreserved: number;
  languagesSupported: number;
  eldersEngaged: number;
  communityDAOs: number;
  heritageNFTs: number;
  culturalVelocity: number;
  generationalFlow: number;
}

export interface SovereignMetrics {
  zeroCloudUsers: number;
  dataNeverExitedDevice: boolean;
  federatedLearningParticipants: number;
  sovereignTransactions: number;
  privacyScore: number;
}
