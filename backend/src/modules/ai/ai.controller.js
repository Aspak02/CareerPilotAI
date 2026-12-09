import { sendSuccess } from '../../utils/response.js';
import {
  ASSISTANT_SYSTEM_INSTRUCTION,
  buildChatPrompt,
  chatResponseOutputSchema
} from './ai.schemas.js';
import { generateValidatedJson } from './geminiClient.js';

export function createAiController({ geminiService }) {
  return {
    async chat(req, res) {
      const { message, history } = req.body;

      const output = await generateValidatedJson({
        generateText: ({ systemInstruction, userContent }) =>
          geminiService.generateText({ systemInstruction, userContent }),
        systemInstruction: ASSISTANT_SYSTEM_INSTRUCTION,
        userContent: buildChatPrompt({ message, history }),
        schema: chatResponseOutputSchema,
        maxRetries: 1
      });

      return sendSuccess(res, {
        reply: output.reply,
        suggestedFollowUps: output.suggestedFollowUps,
        disclaimer: output.disclaimer
      });
    }
  };
}

