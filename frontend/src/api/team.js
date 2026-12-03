import client from './client';

export const scopedActivity = (limit = 50) =>
  client.get('/activity', { params: { limit } });

export const listManagers = () => client.get('/users/managers');

export const listTeamInvestigators = () => client.get('/users/investigators');

export const teamOverview = () => client.get('/users/teams');

export const assignManager = (userId, managerId) =>
  client.put(`/users/${userId}/manager`, { managerId });

export const removeManager = (userId) =>
  client.put(`/users/${userId}/manager`, { managerId: null });

export default {
  scopedActivity,
  listManagers,
  listTeamInvestigators,
  teamOverview,
  assignManager,
  removeManager
};
