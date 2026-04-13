package cn.ctkqiang.lianjiascraper.controllers;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.lang.NonNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import cn.ctkqiang.lianjiascraper.models.House;

/**
 * 链家网站爬虫核心类（优化版 - 反反爬虫）
 * 
 * 优化内容：
 * 1. 随机延时机制（10-30 分钟）
 * 2. User-Agent 轮换池
 * 3. 请求头优化
 * 4. 失败重试机制
 * 5. 超时控制
 * 
 * @author 钟智强
 * @version 2.0 (反反爬虫优化版)
 */
public class Scrapper {
    /** 链家网站基础 URL - 上海二手房 (页码从 1 开始) */
    private static final String URL = "https://sh.lianjia.com/ershoufang/";
    
    /** 最小延时：3 秒 (毫秒) - 测试用 */
    private static final int MIN_DELAY_MS = 3000;
    
    /** 最大延时：8 秒 (毫秒) - 测试用 */
    private static final int MAX_DELAY_MS = 8000;
    
    /** 请求超时：30 秒 */
    private static final int TIMEOUT_MS = 30000;
    
    /** 最大重试次数 */
    private static final int MAX_RETRY = 3;
    
    /** User-Agent 轮换池 */
    private static final String[] USER_AGENTS = {
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:121.0) Gecko/20100101 Firefox/121.0",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.2 Safari/605.1.15"
    };
    
    /** 随机数生成器 */
    private static final Random RANDOM = new Random();

    /**
     * 随机延时（10-30 分钟）
     * 
     * 用于避免被反爬虫机制识别，模拟人类行为
     */
    public void randomDelay() {
        int delay = MIN_DELAY_MS + RANDOM.nextInt(MAX_DELAY_MS - MIN_DELAY_MS);
        System.out.println("[INFO] 随机延时：" + (delay / 1000 / 60) + "分" + (delay / 1000 % 60) + "秒");
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[ERROR] 延时被中断");
        }
    }

    /**
     * 获取随机 User-Agent
     * 
     * @return 随机 User-Agent 字符串
     */
    private String getRandomUserAgent() {
        String ua = USER_AGENTS[RANDOM.nextInt(USER_AGENTS.length)];
        System.out.println("[INFO] User-Agent: " + ua.substring(0, 50) + "...");
        return ua;
    }

    /**
     * 爬取指定城市的房源数据（优化版）
     * 
     * @param Province 城市名称，不能为空
     * @return 房源数据列表
     * @throws IOException 网络请求异常
     */
    /**
     * 爬取上海房源数据
     * @param page 页码 (如 "pg1", "pg2") 或区域关键词 (如 "rs浦东")
     */
    public List<House> scrapeLianjia(@NonNull String page) throws IOException {
        System.out.println("[INFO] 开始爬取：" + page);
        
        // 随机延时（反反爬虫核心）
        randomDelay();
        
        // 获取随机 User-Agent
        String userAgent = getRandomUserAgent();
        
        // 执行爬取（带重试机制）
        int retryCount = 0;
        while (retryCount < MAX_RETRY) {
            try {
                String fullUrl = URL + page;
                System.out.println("[INFO] 请求 URL: " + fullUrl + " (尝试 " + (retryCount + 1) + "/" + MAX_RETRY + ")");
                
                // 构建请求，模拟浏览器
                Document doc = Jsoup.connect(fullUrl)
                        .header("User-Agent", userAgent)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                        .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                        .header("Accept-Encoding", "gzip, deflate, br")
                        .header("Connection", "keep-alive")
                        .header("Upgrade-Insecure-Requests", "1")
                        .header("Cache-Control", "max-age=0")
                        .referrer("https://bj.lianjia.com/")
                        .timeout(TIMEOUT_MS)
                        .get();

                // 选择所有房源列表项（上海二手房页面结构）
                Elements listings = doc.select("ul.sellListContent li.clearfix");
                List<House> houses = new ArrayList<>();

                // 遍历每个房源，提取信息
                for (Element listing : listings) {
                    // 提取房源标题
                    String title = listing.select("div.title a").text();
                    // 提取房源总价
                    String totalPrice = listing.select("div.totalPrice span").text();
                    // 提取房源单价
                    String unitPrice = listing.select("div.unitPrice span").attr("data-price");
                    // 提取房源信息（户型/面积/楼层）
                    String houseInfo = listing.select("div.houseInfo").text();
                    // 提取房源位置
                    String position = listing.select("div.positionInfo").text();
                    // 提取房源图片 URL
                    String imageUrl = listing.select("img.ljLazyLoad").attr("src");
                    // 构建完整的房源详情页 URL
                    String url = listing.select("div.title a").attr("href");

                    // 只添加有标题的房源
                    if (!title.isEmpty()) {
                        House house = new House();
                        house.setTitle(title);
                        house.setTotalPrice(totalPrice);
                        house.setUnitPrice(unitPrice);
                        house.setAddress(position);
                        house.setImageUrl(imageUrl);
                        house.setDetailUrl(url);
                        
                        // 解析 houseInfo (如：2 室 1 厅 | 78.56 平米 | 中楼层 | 南北)
                        if (!houseInfo.isEmpty()) {
                            String[] parts = houseInfo.split("\\|");
                            if (parts.length >= 3) {
                                house.setHouseType(parts[0].trim());
                                house.setArea(parts[1].trim());
                                house.setFloor(parts[2].trim());
                            }
                        }
                        
                        houses.add(house);
                    }
                }
                
                System.out.println("[INFO] 爬取成功，共 " + houses.size() + " 条房源");
                return houses;
                
            } catch (IOException e) {
                retryCount++;
                System.err.println("[WARN] 爬取失败 (第 " + retryCount + "次): " + e.getMessage());
                
                if (retryCount >= MAX_RETRY) {
                    System.err.println("[ERROR] 达到最大重试次数，放弃爬取");
                    throw e;
                }
                
                // 重试前等待 1-3 分钟
                int retryDelay = 60000 + RANDOM.nextInt(120000);
                System.out.println("[INFO] " + retryDelay/1000 + "秒后重试...");
                try {
                    Thread.sleep(retryDelay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("重试被中断", ie);
                }
            }
        }
        
        // 理论上不会执行到这里
        return new ArrayList<>();
    }
    
    /**
     * 测试方法：验证随机延时
     */
    public static void main(String[] args) {
        Scrapper scrapper = new Scrapper();
        System.out.println("测试随机延时机制:");
        for (int i = 0; i < 5; i++) {
            System.out.print("第 " + (i+1) + "次：");
            scrapper.randomDelay();
        }
    }
}
