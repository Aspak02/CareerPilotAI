import { z } from 'zod';

const optionalShortText = (max) =>
  z.string().trim().max(max).nullable().optional();

export const updateProfileSchema = z.object({
  displayName: z.string().trim().min(1, 'Display name is required.').max(100),
  headline: optionalShortText(160),
  location: optionalShortText(120),
  educationLevel: optionalShortText(120),
  experienceLevel: optionalShortText(80),
  careerSummary: optionalShortText(1000),
  skills: z
    .array(z.string().trim().min(1, 'Skill cannot be blank.').max(50))
    .max(30, 'You can list up to 30 skills.')
    .optional()
    .default([])
});

export function computeProfileCompletion(profile) {
  const checks = [
    Boolean(profile.displayName?.trim()),
    Boolean(profile.headline?.trim()),
    Boolean(profile.educationLevel?.trim()),
    Boolean(profile.experienceLevel?.trim()),
    Boolean(profile.careerSummary?.trim()),
    Array.isArray(profile.skills) && profile.skills.length > 0
  ];
  const completed = checks.filter(Boolean).length;
  return Math.round((completed / checks.length) * 100);
}

