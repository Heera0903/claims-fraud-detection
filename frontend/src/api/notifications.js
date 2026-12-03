import client from './client';

export const listNotifications = (limit = 50) =>
  client.get('/notifications', { params: { limit } });

export const unreadCount = () => client.get('/notifications/unread-count');

export const markNotificationRead = (id) => client.post(`/notifications/${id}/read`);

export const markAllNotificationsRead = () => client.post('/notifications/read-all');

export default {
  listNotifications,
  unreadCount,
  markNotificationRead,
  markAllNotificationsRead
};
