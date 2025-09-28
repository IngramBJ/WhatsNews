package com.example.whatsnews.util

object RssSourceManager {
    // 国内新闻RSS源
    val domesticNewsSources = listOf(
        "https://www.chinanews.com.cn/rss/scroll-news.xml", // 中国新闻网
        "https://plink.anyfeeder.com/people/politics", // 人民网政治
        "https://plink.anyfeeder.com/people/world" , //人民网国际
        //"http://news.baidu.com/n?cmd=1&class=civilnews&tn=rss&sub=0", //百度
        "https://a.jiemian.com/index.php?m=article&a=rss" , //界面新闻
        "https://plink.anyfeeder.com/guangmingribao" , //光明日报
        //"https://plink.anyfeeder.com/bbc/cn" , //BBC
        "https://www.solidot.org/index.rss" , //solidot
        //"https://plink.anyfeeder.com/jingjiribao" , //经济日报
        //"https://plink.anyfeeder.com/qstheory" , //求是网
        "https://plink.anyfeeder.com/dapenti/xilei" , //喷嚏网
        //"https://plink.anyfeeder.com/nytimes/cn" , // 纽约时报
        //"https://rss.aishort.top/?type=baidu" , //百度新闻
    )

    // 体娱潮流（以前定的是国际新闻懒得改了）
    val internationalNewsSources = listOf(
        "https://tumutanzi.com/feed" , //土木坛子
        "http://www.logonews.cn/feed" , //标志情报局√
        //"https://hypebeast.cn/feed" , //HYPEBEAST
        //"http://anotherdayu.com/feed" , //Another Dayu
        //"https://bbs.hupu.com/rss" , //虎扑
        //"http://www.people.com.cn/rss/sports.xml" , //人民网体育
        "https://www.chinanews.com.cn/rss/sports.xml" , //中新网体育√
        //"http://moviesoon.com/news/feed/" , //影像日报
        //"www.shuge.org/feed/" , //书格
        "https://www.toodaylab.com/feed" , //理想生活实验室√
        "https://weekly.tw93.fun/rss.xml" , //潮流周刊√
        //"http://luxe.co/feed" , //华丽志
        "https://www.espn.com/espn/rss/news" , //ESPN Sport√
        "http://www.yinfans.me/feed" , //音范丝
        "https://anyway.fm/rss.xml" , //Anyway
        //"http://www.yohoboys.com/rss" , //YOHO!
        //"https://www.douban.com/feed/review/book" , //豆瓣书评
        //"https://www.douban.com/feed/review/movie" , //豆瓣影评
        //"https://www.kaiak.tw/feed/" , //城市美学新态度
        //"https://www.shoppingdesign.com.tw/rss" , //ShoppingDesign
        //"http://www.u-acg.com/feed" , //U-ACG
    )

    // 科技资讯（以前定的是体育新闻懒得改了）
    val sportsNewsSources = listOf(
        "https://www.ithome.com/rss/" , //IT之家√
        "https://sspai.com/feed" , //少数派√
        "https://www.geekpark.net/rss" , //极客公园√
        //"http://feed.iplaysoft.com/" , //异次元软件世界
        //"http://feeds.appinn.com/appinns" , //小众软件
        "https://www.yystv.cn/rss/feed" , //游研社√
        "https://plink.anyfeeder.com/ifanr" , //爱范儿√
        "https://www.chuapp.com/feed" , //触乐√
        "https://www.woshipm.com/feed" , //人人都是产品经理√
        "https://plink.anyfeeder.com/gcores" , //机核√
        "https://www.ruanyifeng.com/blog/atom.xml" , //阮一峰的日志
        "https://www.kawabangga.com/feed" , //卡瓦邦噶
        //"elmagnifico.tech/feed.xml" , //Elmagnifico
        "https://www.leavesongs.com/feed/" , //离别歌
        //"https://plink.anyfeeder.com/cnbeta" , //cnbeta
    )

    // 英文原刊RSS源
    val englishNewsSources = listOf(
        //"https://www.highsnobiety.com/feeds/rss" , //Highsnobiety
        "https://www.spiked-online.com/feed/", // Spiked - 英国政治文化评论(ok)
        "http://www.marginalrevolution.com/marginalrevolution/index.rdf", // Marginal Revolution - 经济学博客(ok)
        "https://fs.blog/feed", //Farnam Street(ok)
        "https://mjtsai.com/blog/feed/" , //Michael Tsai(ok)
        "http://www.anothermag.com/feed" , //AnOther
        "https://daringfireball.net/feeds/main" , //DaringFireball(ok)
        "https://www.profgalloway.com/feed/" , //NoMercy
        "https://overreacted.io/rss.xml" , //Dan Abramov
        //"https://plink.anyfeeder.com/businessinsider" , //Business Insider
        "https://plink.anyfeeder.com/vice" , //vice
        //"https://plink.anyfeeder.com/zerohedge" , //Zerohedge
        //"https://plink.anyfeeder.com/time" , //Time
        "https://plink.anyfeeder.com/longreads" , //Longreads
        //"https://plink.anyfeeder.com/bbc/learningenglish" , //BBC LearningEnglish
    )

    // 获取随机RSS源
    fun getRandomSource(category: String): String {
        val sources = when (category) {
            "domestic" -> domesticNewsSources
            "international" -> internationalNewsSources
            "sports" -> sportsNewsSources
            "english" -> englishNewsSources
            else -> domesticNewsSources
        }
        return sources.random()
    }

    // 获取所有RSS源
    fun getAllSources(category: String): List<String> {
        return when (category) {
            "domestic" -> domesticNewsSources
            "international" -> internationalNewsSources
            "sports" -> sportsNewsSources
            "english" -> englishNewsSources
            else -> domesticNewsSources
        }
    }

    // 获取源名称
    fun getSourceName(url: String): String {
        return when {
            url.contains("longform.org") -> "Longform"
            url.contains("spiked-online.com") -> "Spiked"
            url.contains("marginalrevolution.com") -> "Marginal Revolution"
            url.contains("propublica.org") -> "ProPublica"
            url.contains("knowablemagazine.org") -> "Knowable Magazine"
            url.contains("wallpaper.com") -> "Wallpaper"
            url.contains("chinanews.com.cn") -> "中国新闻网"
            url.contains("huxiu.com") -> "虎嗅网"
            url.contains("people/politics") -> "人民网政治"
            url.contains("people/world") -> "人民网国际"
            url.contains("zhihu") -> "知乎日报"
            url.contains("baidu.com") -> "百度新闻"
            url.contains("jiemian") -> "界面新闻"
            url.contains("thepaper") -> "澎湃新闻"
            url.contains("fs.blog") -> "Farnam Street"
            url.contains("guangming") -> "光明日报"
            url.contains("infzm") -> "南方周末"
            url.contains("mjtsai") -> "Michael Tsai"
            url.contains("daringfireball") -> "DaringFireball"
            url.contains("anothermag") -> "AnOther"
            url.contains("profgalloway") -> "NoMercy"
            url.contains("ithome") -> "IT之家"
            url.contains("sspai") -> "少数派"
            url.contains("geekpark") -> "极客公园"
            url.contains("playsoft") -> "异次元软件世界"
            url.contains("appinn") -> "小众软件"
            url.contains("tooday") -> "理想生活实验室"
            url.contains("hellogithub") -> "HelloGithub月刊"
            url.contains("yystv") -> "游研社"
            url.contains("overreacted") -> "Dan Abramov"
            url.contains("bbc") -> "BBC"
            url.contains("ifanr") -> "爱范儿"
            url.contains("solidot") -> "solidot"
            url.contains("chuapp") -> "触乐"
            url.contains("woshipm") -> "人人都是产品经理"
            url.contains("jingjiribao") -> "经济日报"
            url.contains("paper.ce") -> "经济日报"
            url.contains("gcores") -> "机核"
            url.contains("review/book") -> "豆瓣书评"
            url.contains("review/movie") -> "豆瓣影评"
            url.contains("insider") -> "Business Insider"
            url.contains("vice") -> "vice"
            url.contains("qstheory") -> "求是网"
            url.contains("dapenti") -> "喷嚏网"
            url.contains("zerohedge") -> "Zerohedge"
            url.contains("time") -> "Time"
            url.contains("nytimes") -> "纽约时报"
            url.contains("longreads") -> "Longreads"
            url.contains("weekly") -> "潮流周刊"
            url.contains("luxe") -> "华丽志"
            url.contains("hypebeast") -> "HYPEBEAST"
            url.contains("yoho") -> "YOHO!"
            url.contains("logonews") -> "标志情报局"
            url.contains("ruanyifeng") -> "阮一峰的日志"
            url.contains("cnbeta") -> "cnbeta"
            url.contains("anotherdayu") -> "Another Dayu"
            url.contains("moviesoon") -> "影像日报"
            url.contains("shuge") -> "书格"
            url.contains("people/sports") -> "人民网体育"
            url.contains("espn") -> "ESPN Sport"
            url.contains("highsnobiety") -> "Highsnobiety"
            url.contains("kawabangga") -> "卡瓦邦噶"
            url.contains("kaiak") -> "KAIAK"
            url.contains("shoppingdesign") -> "ShoppingDesign"
            url.contains("u-acg") -> "U-ACG"
            url.contains("yinfans") -> "音范丝"
            url.contains("anyway") -> "Anyway"
            url.contains("learningenglish") -> "BBC英语教学"
            url.contains("elmagnifico") -> "Elmagnifico"
            url.contains("leavesong") -> "离别歌"
            url.contains("tumutanzi") -> "土木坛子"

            else -> "未知来源"
        }
    }
}