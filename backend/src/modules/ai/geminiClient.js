import { GoogleGenAI } from '@google/genai';
import { ApiError } from '../../utils/apiError.js';

export function stripMarkdownJsonFences(rawText) {
  const trimmed = String(rawText ?? '').trim();
  const fenced = trimmed.match(/^```(?:json)?\s*([\s\S]*?)\s*```$/i);
  return fenced ? fenced[1].trim() : trimmed;
}

export async function generateValidatedJson({
  generateText,
  systemInstruction,
  userContent,
  schema,
  maxRetries = 1
}) {
  let attempts = 0;
  while (attempts <= maxRetries) {
    const raw = await generateText({ systemInstruction, userContent });
    const cleaned = stripMarkdownJsonFences(raw);
    try {
      const parsedJson = JSON.parse(cleaned);
      const validated = schema.safeParse(parsedJson);
      if (validated.success) {
        return validated.data;
      }
    } catch {
      // Retry if attempts remain
    }
    attempts += 1;
  }

  throw new ApiError(
    502,
    'AI_INVALID_RESPONSE',
    'AI returned an invalid structured response. Please try again.'
  );
}

export function createGeminiService({ apiKey, model = 'gemini-2.5-flash', timeoutMs = 25_000 } = {}) {
  const client = apiKey ? new GoogleGenAI({ apiKey }) : null;

  return {
    isConfigured() {
      return Boolean(client);
    },

    async generateText({ systemInstruction, userContent }) {
      if (!client) {
        throw new ApiError(
          503,
          'AI_NOT_CONFIGURED',
          'Gemini AI service is not configured on this server.'
        );
      }

      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), timeoutMs);

      try {
        const response = await client.models.generateContent({
          model,
          contents: userContent,
          config: {
            systemInstruction,
            responseMimeType: 'application/json',
            temperature: 0.2,
            abortSignal: controller.signal
          }
        });
        return response?.text ?? '';
      } catch (err) {
        if (err?.name === 'AbortError' || controller.signal.aborted) {
          throw new ApiError(504, 'AI_TIMEOUT', 'AI request timed out. Please try again.');
        }
        const status = err?.status ?? err?.code;
        if (status === 429 || String(err?.message).includes('RESOURCE_EXHAUSTED')) {
          throw new ApiError(
            429,
            'AI_QUOTA_EXCEEDED',
            'AI free-tier quota limit reached. Please wait and try again later.'
          );
        }
        throw new ApiError(
          502,
          'AI_PROVIDER_ERROR',
          'Unable to get a response from the AI provider right now.'
        );
      } finally {
        clearTimeout(timer);
      }
    }
  };
}

