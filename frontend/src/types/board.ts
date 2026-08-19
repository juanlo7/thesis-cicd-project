/**
 * Board contract, mirrored from `adapters/rest/dto/**\/board`.
 *
 * Watch the asymmetries: lists are read as `title` but created with `name`,
 * check items use `checked` while subtasks use `completed`.
 */

export type BoardState = 'ACTIVE' | 'LOCKED';
export type BoardRole = 'OWNER' | 'WRITER' | 'READER';
export type CardType = 'TASK' | 'CHECKLIST';

/** Roles that can be assigned to a member; OWNER is fixed at creation. */
export const ASSIGNABLE_ROLES: readonly BoardRole[] = ['WRITER', 'READER'];

export interface Tag {
  id: string;
  name: string;
  colorHex: string;
}

export interface SubTask {
  id: string;
  name: string;
  description: string;
  completed: boolean;
}

export interface CheckItem {
  id: string;
  name: string;
  checked: boolean;
}

export interface Card {
  id: string;
  type: CardType;
  name: string;
  description: string;
  completed: boolean;
  tagIds: string[];
  /** Always present; empty for CHECKLIST cards. */
  subTasks: SubTask[];
  /** Always present; empty for TASK cards. */
  checkItems: CheckItem[];
}

export interface CardList {
  id: string;
  title: string;
  maxSize: number | null;
  /** True for the "completed" list, which can never be deleted. */
  undroppable: boolean;
  cards: Card[];
}

export interface Member {
  userId: string;
  name: string;
  email: string;
  role: BoardRole;
}

export interface Board {
  id: string;
  name: string;
  state: BoardState;
  ownerId: string;
  members: Member[];
  lists: CardList[];
  tags: Tag[];
}

/** Result of filtering cards by tag: the card plus where it lives. */
export interface TaggedCard {
  listId: string;
  listTitle: string;
  card: Card;
}
