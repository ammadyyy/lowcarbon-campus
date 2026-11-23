package com.campus.lowcarbon.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.campus.lowcarbon.common.NotFoundException;
import com.campus.lowcarbon.common.ValidationException;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.ItemMessageDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.domain.Item;
import com.campus.lowcarbon.domain.ItemMessage;
import com.campus.lowcarbon.domain.User;

/**
 * 供需沟通服务（迭代三）：围绕物品的公开留言。
 * <p>留言挂在物品下，接收者固定为该物品的发布者，界面上等同于"提问—回答"。</p>
 */
public class MessageService {

    private static final Logger log = LoggerFactory.getLogger(MessageService.class);

    private final UserDao userDao;
    private final ItemDao itemDao;
    private final ItemMessageDao messageDao;

    public MessageService(UserDao userDao, ItemDao itemDao, ItemMessageDao messageDao) {
        if (userDao == null || itemDao == null || messageDao == null) {
            throw new IllegalArgumentException("MessageService 依赖不能为空");
        }
        this.userDao = userDao;
        this.itemDao = itemDao;
        this.messageDao = messageDao;
    }

    /**
     * 给某件物品留言（接收者是发布者）。
     *
     * @param fromUserId 发送者
     * @param itemId     物品
     * @param content    留言内容，1~200 字
     */
    public ItemMessage send(long fromUserId, long itemId, String content) {
        User from = requireActiveUser(fromUserId);
        Item item = itemDao.findById(itemId).orElseThrow(() -> Item.notFound(itemId));
        if (item.getOwnerId() == fromUserId) {
            throw new ValidationException("不能给自己发布的物品留言");
        }
        ItemMessage message = ItemMessage.builder()
                .itemId(itemId)
                .fromUserId(from.getId())
                .toUserId(item.getOwnerId())
                .content(content)
                .createdAt(LocalDateTime.now())
                .build();
        ItemMessage saved = messageDao.insert(message);
        log.info("物品留言：item={}, from={}, to={}", itemId, fromUserId, item.getOwnerId());
        return saved;
    }

    /** 某件物品下的留言（按时间正序）。 */
    public List<ItemMessage> listByItem(long itemId) {
        return messageDao.findByItem(itemId);
    }

    /** 我收到的留言。 */
    public List<ItemMessage> inbox(long userId) {
        return messageDao.findInbox(userId);
    }

    public int countByItem(long itemId) {
        return messageDao.countByItem(itemId);
    }

    private User requireActiveUser(long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("用户不存在：id=" + userId));
        user.ensureActive();
        return user;
    }
}
