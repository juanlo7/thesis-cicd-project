import type { Board, Card, CardList } from '../../../types/board';

export interface CardLocation {
  card: Card;
  list: CardList;
}

/** Locates a card inside the board together with the list holding it. */
export function findCard(board: Board, cardId: string): CardLocation | null {
  for (const list of board.lists) {
    const card = list.cards.find((candidate) => candidate.id === cardId);
    if (card) {
      return { card, list };
    }
  }
  return null;
}
