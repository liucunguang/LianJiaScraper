package cn.ctkqiang.lianjiascraper.controllers;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.*;
import org.springframework.lang.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import cn.ctkqiang.lianjiascraper.models.House;

/**
 * 链家网站爬虫核心类（Playwright 浏览器自动化版）
 * 
 * 优化内容：
 * 1. 使用 Playwright 模拟真实浏览器
 * 2. 可执行 JavaScript，绕过反爬
 * 3. 支持无头模式
 * 4. 随机延时 + User-Agent 轮换
 * 
 * @author 光光房奴
 * @version 3.0 (Playwright 版)
 */
public class ScrapperPlaywright {
    
    /** 链家网站基础 URL - 上海二手房 */
    private static final String BASE_URL = "https://sh.lianjia.com/ershoufang/";
    
    /** 最小延时：3 秒 (毫秒) */
    private static final int MIN_DELAY_MS = 3000;
    
    /** 最大延时：8 秒 (毫秒) */
    private static final int MAX_DELAY_MS = 8000;
    
    /** 页面加载等待时间：5 秒 */
    private static final int PAGE_LOAD_WAIT_MS = 5000;
    
    /** 随机数生成器 */
    private static final Random RANDOM = new Random();
    
    /** User-Agent 轮换池 */
    private static final String[] USER_AGENTS = {
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:121.0) Gecko/20100101 Firefox/121.0",
    };

    /**
     * 随机延时
     */
    public void randomDelay() {
        int delay = MIN_DELAY_MS + RANDOM.nextInt(MAX_DELAY_MS - MIN_DELAY_MS);
        System.out.println("[INFO] 随机延时：" + (delay / 1000) + "秒");
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[ERROR] 延时被中断");
        }
    }

    /**
     * 获取随机 User-Agent
     */
    private String getRandomUserAgent() {
        String ua = USER_AGENTS[RANDOM.nextInt(USER_AGENTS.length)];
        System.out.println("[INFO] User-Agent: " + ua.substring(0, 50) + "...");
        return ua;
    }

    /**
     * 爬取链家房源数据（Playwright 版）
     * 
     * @param page 页码（如 "pg1", "pg2"）或区域关键词
     * @return 房源数据列表
     */
    public List<House> scrapeLianjia(@NonNull String page) {
        System.out.println("[INFO] 开始爬取：" + page);
        
        List<House> houses = new ArrayList<>();
        
        // 随机延时
        randomDelay();
        
        try (Playwright playwright = Playwright.create()) {
            // 启动浏览器（无头模式）
            Browser browser = playwright.chromium().launch(
                new BrowserType.LaunchOptions()
                    .setHeadless(true)
                    .setArgs(List.of(
                        "--no-sandbox",
                        "--disable-setuid-sandbox",
                        "--disable-dev-shm-usage",
                        "--disable-gpu"
                    ))
            );
            
            // 创建浏览器上下文
            BrowserContext context = browser.newContext(
                new Browser.NewContextOptions()
                    .setUserAgent(getRandomUserAgent())
                    .setViewportSize(1920, 1080)
                    .setLocale("zh-CN")
            );
            
            // 创建新页面
            com.microsoft.playwright.Page browserPage = context.newPage();
            
            // 构造完整 URL
            String fullUrl = BASE_URL + page;
            System.out.println("[INFO] 访问 URL: " + fullUrl);
            
            // 访问页面
            Response response = browserPage.navigate(fullUrl, 
                new Page.NavigateOptions()
                    .setTimeout(30000)
                    .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
            );
            
            // 检查响应状态
            if (response.status() != 200) {
                System.err.println("[ERROR] 页面返回状态码：" + response.status());
                browser.close();
                return houses;
            }
            
            // 等待页面加载（执行 JavaScript）
            System.out.println("[INFO] 等待页面加载...");
            browserPage.waitForTimeout(PAGE_LOAD_WAIT_MS);
            
            // 检查是否是验证码页面
            String pageTitle = browserPage.title();
            if (pageTitle != null && (pageTitle.contains("验证码") || pageTitle.contains("CAPTCHA"))) {
                System.err.println("[ERROR] 触发验证码页面");
                browser.close();
                return houses;
            }
            
            // 等待房源列表加载
            try {
                browserPage.waitForSelector("ul.sellListContent", 
                    new Page.WaitForSelectorOptions()
                        .setTimeout(10000)
                );
            } catch (PlaywrightException e) {
                System.err.println("[ERROR] 未找到房源列表，可能触发反爬");
                browser.close();
                return houses;
            }
            
            // 提取房源数据
            System.out.println("[INFO] 提取房源数据...");
            List<ElementHandle> listings = browserPage.querySelectorAll("ul.sellListContent li.clearfix");
            System.out.println("[INFO] 找到 " + listings.size() + " 套房源");
            
            for (ElementHandle listing : listings) {
                try {
                    House house = extractHouseData(browserPage, listing);
                    if (house != null && house.getTitle() != null && !house.getTitle().isEmpty()) {
                        houses.add(house);
                    }
                } catch (Exception e) {
                    System.err.println("[WARN] 提取房源数据失败：" + e.getMessage());
                }
            }
            
            System.out.println("[INFO] 爬取成功，共 " + houses.size() + " 套房源");
            browser.close();
            
        } catch (Exception e) {
            System.err.println("[ERROR] 爬取失败：" + e.getMessage());
            e.printStackTrace();
        }
        
        return houses;
    }
    
    /**
     * 提取单套房源数据
     */
    private House extractHouseData(com.microsoft.playwright.Page page, ElementHandle listing) {
        House house = new House();
        
        try {
            // 提取标题
            ElementHandle titleEl = listing.querySelector("div.title a");
            if (titleEl != null) {
                house.setTitle(titleEl.innerText().trim());
            }
            
            // 提取总价
            ElementHandle totalPriceEl = listing.querySelector("div.totalPrice span");
            if (totalPriceEl != null) {
                house.setTotalPrice(totalPriceEl.innerText().trim());
            }
            
            // 提取单价
            ElementHandle unitPriceEl = listing.querySelector("div.unitPrice span");
            if (unitPriceEl != null) {
                String unitPrice = unitPriceEl.getAttribute("data-price");
                house.setUnitPrice(unitPrice);
            }
            
            // 提取房源信息（户型/面积/楼层）
            ElementHandle houseInfoEl = listing.querySelector("div.houseInfo");
            if (houseInfoEl != null) {
                String houseInfo = houseInfoEl.innerText().trim();
                String[] parts = houseInfo.split("\\|");
                if (parts.length >= 3) {
                    house.setHouseType(parts[0].trim());
                    house.setArea(parts[1].trim());
                    house.setFloor(parts[2].trim());
                }
            }
            
            // 提取位置
            ElementHandle positionEl = listing.querySelector("div.positionInfo");
            if (positionEl != null) {
                house.setAddress(positionEl.innerText().trim());
            }
            
            // 提取图片 URL
            ElementHandle imgEl = listing.querySelector("img.ljLazyLoad");
            if (imgEl != null) {
                house.setImageUrl(imgEl.getAttribute("src"));
            }
            
            // 提取详情页 URL
            ElementHandle linkEl = listing.querySelector("div.title a");
            if (linkEl != null) {
                String href = linkEl.getAttribute("href");
                if (href != null) {
                    house.setDetailUrl(href.startsWith("http") ? href : "https://sh.lianjia.com" + href);
                }
            }
            
        } catch (Exception e) {
            System.err.println("[WARN] 提取数据失败：" + e.getMessage());
        }
        
        return house;
    }
    
    /**
     * 测试方法
     */
    public static void main(String[] args) {
        ScrapperPlaywright scrapper = new ScrapperPlaywright();
        
        System.out.println("=".repeat(60));
        System.out.println("链家爬虫 Playwright 版测试");
        System.out.println("=".repeat(60));
        
        List<House> houses = scrapper.scrapeLianjia("pg1");
        
        System.out.println("\n爬取结果:");
        System.out.println("共找到 " + houses.size() + " 套房源\n");
        
        for (int i = 0; i < Math.min(5, houses.size()); i++) {
            House h = houses.get(i);
            System.out.println((i+1) + ". " + h.getTitle());
            System.out.println("   价格：" + h.getTotalPrice() + "万");
            System.out.println("   单价：" + h.getUnitPrice() + "元/㎡");
            System.out.println("   户型：" + h.getHouseType());
            System.out.println("   面积：" + h.getArea());
            System.out.println("   楼层：" + h.getFloor());
            System.out.println("   位置：" + h.getAddress());
            System.out.println();
        }
    }
}
