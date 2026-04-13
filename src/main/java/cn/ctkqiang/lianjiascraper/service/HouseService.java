package cn.ctkqiang.lianjiascraper.service;

import cn.ctkqiang.lianjiascraper.models.House;
import cn.ctkqiang.lianjiascraper.repository.HouseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 房源数据服务层
 * 负责爬取数据的入库、去重、查询
 * 
 * @author 光光房奴
 * @version 1.0
 */
@Service
public class HouseService {

    private static final Logger logger = LoggerFactory.getLogger(HouseService.class);

    @Autowired
    private HouseRepository houseRepository;

    /**
     * 批量保存房源数据（去重）
     * 
     * @param houses   爬取到的房源列表
     * @param province 城市代码
     * @return 新增数量
     */
    @Transactional
    public int saveHouses(List<House> houses, String province) {
        int newCount = 0;
        int updateCount = 0;

        for (House house : houses) {
            if (house.getDetailUrl() == null || house.getDetailUrl().isEmpty()) {
                continue;
            }

            try {
                var existing = houseRepository.findByDetailUrl(house.getDetailUrl());
                if (existing.isPresent()) {
                    // 更新已有记录
                    House existingHouse = existing.get();
                    existingHouse.setTitle(house.getTitle());
                    existingHouse.setTotalPrice(house.getPrice());
                    existingHouse.setAddress(house.getLocation());
                    existingHouse.setImageUrl(house.getImageUrl());
                    existingHouse.setUpdatedAt(LocalDateTime.now());
                    houseRepository.save(existingHouse);
                    updateCount++;
                } else {
                    // 新增记录
                    house.setProvince(province);
                    house.setCreatedAt(LocalDateTime.now());
                    house.setUpdatedAt(LocalDateTime.now());
                    houseRepository.save(house);
                    newCount++;
                }
            } catch (Exception e) {
                logger.warn("保存房源失败: {} - {}", house.getTitle(), e.getMessage());
            }
        }

        logger.info("入库完成: 新增 {} 条, 更新 {} 条, 城市: {}", newCount, updateCount, province);
        return newCount;
    }

    /** 查询所有房源 */
    public List<House> findAll() {
        return houseRepository.findAll();
    }

    /** 按城市查询 */
    public List<House> findByProvince(String province) {
        return houseRepository.findByProvince(province);
    }

    /** 搜索小区 */
    public List<House> searchByCommunity(String keyword) {
        return houseRepository.findByCommunityContaining(keyword);
    }

    /** 统计总数 */
    public long count() {
        return houseRepository.count();
    }

    /** 统计某城市数量 */
    public long countByProvince(String province) {
        return houseRepository.countByProvince(province);
    }

    /** 获取所有城市 */
    public List<String> getProvinces() {
        return houseRepository.findDistinctProvinces();
    }
}
