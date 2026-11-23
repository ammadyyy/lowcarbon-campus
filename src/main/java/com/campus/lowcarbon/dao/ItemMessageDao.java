package com.campus.lowcarbon.dao;

import java.util.List;

import com.campus.lowcarbon.domain.ItemMessage;

/** 物品留言数据访问接口（迭代三：供需沟通）。 */
public interface ItemMessageDao {

    ItemMessage insert(ItemMessage message);

    /** 某件物品下的留言，按时间正序（先问先答）。 */
    List<ItemMessage> findByItem(long itemId);

    /** 某用户收到的留言（别人问我发布的物品）。 */
    List<ItemMessage> findInbox(long userId);

    /** 某件物品的留言数。 */
    int countByItem(long itemId);
}
