package cn.ctkqiang.lianjiascraper.repository;

import cn.ctkqiang.lianjiascraper.models.House;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 房源数据仓库接口
 * 
 * @author 光光房奴
 * @version 1.0
 */
@Repository
public interface HouseRepository extends JpaRepository<House, Long> {

    /** 按详情 URL 查找（去重用） */
    Optional<House> findByDetailUrl(String detailUrl);

    /** 按城市查找 */
    List<House> findByProvince(String province);

    /** 按区域查找 */
    List<House> findByDistrict(String district);

    /** 按小区名查找 */
    List<House> findByCommunityContaining(String community);

    /** 统计某城市房源数 */
    long countByProvince(String province);

    /** 获取所有不重复的城市 */
    @Query("SELECT DISTINCT h.province FROM House h WHERE h.province IS NOT NULL")
    List<String> findDistinctProvinces();

    /** 检查 URL 是否已存在 */
    boolean existsByDetailUrl(String detailUrl);
}
