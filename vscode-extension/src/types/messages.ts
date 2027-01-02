import type { ChatAnswer } from './chat';
import type { ConnectionResult } from './connection';

export type WebviewMessage =
    | {
        type: 'checkConnection';
    }
    | {
        type: 'prepareProject';
    }
    | {
        type: 'askQuestion';
        requestId: string;
        payload: {
            question: string;
        };
    }
	| {
        type: 'openReference';
        payload: { navigationId: string };
    };

export type ExtensionMessage =
    | {
        type: 'connectionResult';
        payload: ConnectionResult;
    }
    | {
        type: 'answerResult';
        requestId: string;
        payload: ChatAnswer;
    }
    | {
        type: 'answerError';
        requestId: string;
        payload: {
            message: string;
        };
    }

export type AskQuestionMessage = Extract<WebviewMessage,{ type: 'askQuestion' }>;

export type OpenReferenceMessage = Extract<WebviewMessage,{ type: 'openReference' }>;