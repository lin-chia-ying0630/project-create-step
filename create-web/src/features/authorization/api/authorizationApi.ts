import { get, jsonRequest } from '../../../shared/api/apiClient'
import { reviewerDirectoryApi, type ReviewerOption } from '../../../shared/api/reviewerDirectoryApi'

export type { ReviewerOption } from '../../../shared/api/reviewerDirectoryApi'

export interface CurrentAuthorization {
  userId: string
  userName: string
  roleCodes: string[]
  roleNamesZhTw?: string[]
  screenCodes: string[]
  routeNames: string[]
}
export interface UserAuthorization {
  userId: string
  userName: string
  active: boolean
  roleCodes: string[]
}
export interface RoleAuthorization {
  roleCode: string
  roleNameZhTw: string
  active: boolean
  screenCodes: string[]
}
export interface ScreenOption {
  screenCode: string
  screenNameZhTw: string
  routeName: string
}
export interface CreateReviewerRequest {
  userId: string
}
export interface UpdateReviewerRequest {
  userName: string
}

export const authorizationApi = {
  current: () => get<CurrentAuthorization>('/api/v1/authorization/me'),
  users: () => get<UserAuthorization[]>('/api/v1/authorization/users'),
  roles: () => get<RoleAuthorization[]>('/api/v1/authorization/roles'),
  screens: () => get<ScreenOption[]>('/api/v1/authorization/screens'),
  reviewers: (query = ''): Promise<ReviewerOption[]> => reviewerDirectoryApi.findCandidates(query),
  createReviewer: (request: CreateReviewerRequest) =>
    jsonRequest<boolean>('/api/v1/authorization/reviewers', 'POST', request),
  updateReviewer: (userId: string, request: UpdateReviewerRequest) =>
    jsonRequest<boolean>(
      `/api/v1/authorization/reviewers/${encodeURIComponent(userId)}`,
      'PUT',
      request,
    ),
  deleteReviewer: (userId: string) =>
    jsonRequest<boolean>(
      `/api/v1/authorization/reviewers/${encodeURIComponent(userId)}`,
      'DELETE',
      {},
    ),
  createUser: (userId: string, userName: string) =>
    jsonRequest<boolean>('/api/v1/authorization/users', 'POST', { userId, userName }),
  assignRoles: (userId: string, roleCodes: string[]) =>
    jsonRequest<boolean>(`/api/v1/authorization/users/${encodeURIComponent(userId)}/roles`, 'PUT', {
      roleCodes,
    }),
  assignScreens: (roleCode: string, screenCodes: string[]) =>
    jsonRequest<boolean>(
      `/api/v1/authorization/roles/${encodeURIComponent(roleCode)}/screens`,
      'PUT',
      { screenCodes },
    ),
}
