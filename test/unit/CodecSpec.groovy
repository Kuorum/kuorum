import kuorum.AmazonS3KeyCodec
import kuorum.NormalizedCodec
import kuorum.numberCodecs.HiddenPhoneCodec
import kuorum.numberCodecs.ReducedPriceCodec
import kuorum.YoutubeNameCodec
import org.codehaus.groovy.grails.plugins.codecs.HTMLEncoder
import spock.lang.Specification
import spock.lang.Unroll

/**
 * Created by iduetxe on 24/03/14.
 */
class CodecSpec extends Specification {

    private Locale originalLocale

    def setup(){
        // ReducedPriceCodec uses String.format with the JVM default locale: pin it so the spec doesn't depend on the machine (2,5M vs 2.5M)
        originalLocale = Locale.getDefault()
        Locale.setDefault(new Locale("es", "ES"))
        String.metaClass.encodeAsHTML={->
            new HTMLEncoder().encode(delegate)
        }
    }

    def cleanup(){
        Locale.setDefault(originalLocale)
    }

    @Unroll
    void "test KuorumUrlCodec #orgString == #tranformedString"() {
        given:"The kuorumCodec"
        when:
        def res = KuorumUrlCodec.encode(orgString)
        then:
        res == tranformedString
        where:
        orgString           | tranformedString
        "holá pepé"         | "hola-pepe"
        ""                  | ""
        "aâäáeéëê iÍÏï#%/"  |"aaaaeeee-iiii"
        "Aa Ha ÄÁa"         |"aa-ha-aaa"
        "-1-2-3"            |"1-2-3"
        "---1-2-3"          |"1-2-3"
        "1--2"              |"1-2"
    }

    @Unroll
    void "test HtmlLinksCodec #orgString == #tranformedString"() {
        given:"The kuorumCodec"
        when:
        def res = HtmlLinksCodec.encode(orgString)
        then:
        res == tranformedString
        where:
        orgString                               | tranformedString
        "http://hola.com"                       | "<a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>http://hola.com</a>"
        "https://hola.com"                      | "<a href='https://hola.com' target='_blank' rel='nofollow noopener noreferrer'>https://hola.com</a>"
        "httpss://hola.xwzNoExiste"             | "httpss://hola.xwzNoExiste"
        "un barco http://hola.com con vela"     | "un barco <a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>http://hola.com</a> con vela"
        "un barco http://hola.com con vela"     | "un barco <a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>http://hola.com</a> con vela"
        "dos http://urls.com seguidas http://hola.com"     | "dos <a href='http://urls.com' target='_blank' rel='nofollow noopener noreferrer'>http://urls.com</a> seguidas <a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>http://hola.com</a>"
        "urls.com"                              | "<a href='http://urls.com' target='_blank' rel='nofollow noopener noreferrer'>urls.com</a>"
        "urls.co"                               | "<a href='http://urls.co' target='_blank' rel='nofollow noopener noreferrer'>urls.co</a>"
        "urls.es"                               | "<a href='http://urls.es' target='_blank' rel='nofollow noopener noreferrer'>urls.es</a>"
        "urls.mobi"                             | "<a href='http://urls.mobi' target='_blank' rel='nofollow noopener noreferrer'>urls.mobi</a>"
        "http://hola.com/kk/hola"               | "<a href='http://hola.com/kk/hola' target='_blank' rel='nofollow noopener noreferrer'>http://hola.com/kk/hola</a>"
        "hola.com/kk/hola"                      | "<a href='http://hola.com/kk/hola' target='_blank' rel='nofollow noopener noreferrer'>hola.com/kk/hola</a>"
        "hola.com/kk/hola?hh=23"                | "<a href='http://hola.com/kk/hola?hh=23' target='_blank' rel='nofollow noopener noreferrer'>hola.com/kk/hola?hh=23</a>"
        "hola. com/kk/hola"                     | "hola. com/kk/hola"
        ".com"                                  | ".com"
        "Estos:\nhttp://elpais.com/elpais/2014/06/23/media/1403547645_646044.html" | "Estos:\n<a href='http://elpais.com/elpais/2014/06/23/media/1403547645_646044.html' target='_blank' rel='nofollow noopener noreferrer'>http://elpais.com/elpais/2014/06/23/media/1403547645_646044.html</a>"
        "Estos:\rhttp://elpais.com/elpais/2014/06/23/media/1403547645_646044.html" | "Estos:\r<a href='http://elpais.com/elpais/2014/06/23/media/1403547645_646044.html' target='_blank' rel='nofollow noopener noreferrer'>http://elpais.com/elpais/2014/06/23/media/1403547645_646044.html</a>"
        "pongo www.rae.es\nUn" | "pongo <a href='http://www.rae.es' target='_blank' rel='nofollow noopener noreferrer'>www.rae.es</a>\nUn"
    }

    @Unroll
    void "test deleting script tag #orgString == #tranformedString"() {
        given:"The kuorumCodec"
        when:
        def res = RemovingScriptTagsCodec.encode(orgString)
        then:
        res == tranformedString
        where:
        orgString                                            | tranformedString
        "hol <script> alert('') </script>"                   | "hol  alert('') "
        "hol <ScripT> alert('') </script>"                   | "hol  alert('') "
        "hol <SCRIPT> alert('') </scrip>"                    | "hol  alert('') </scrip>"
        "hol <SCRIPT src=''/>"                               | "hol "
        "hol <SCRIPT src='http://jsChungo.com/js'/>"         | "hol "
        "hol <SCRIPT> alert('') </scripT> <B>BLACK</b>"      | "hol  alert('')  <B>BLACK</b>"

    }

    @Unroll
    void "Test youtubeName encoder [youtubeUrl: #youtubeUrl]"(){
        given:"The youtubeNameCodec"
        when:
        String ytbCode = YoutubeNameCodec.decode(youtubeUrl)
        String ytbUrl = YoutubeNameCodec.encode(youtubeCode)
        then:
        resultEmpty?ytbCode =="":ytbCode == youtubeCode
        resultEmpty?ytbUrl == "":ytbUrl == "https://www.youtube.com/watch?v=$youtubeCode"
        where:
        youtubeUrl                                                      | youtubeCode   | resultEmpty
        "https://youtu.be/5fTsCcUD8Kg"                                  | "5fTsCcUD8Kg" | false
        "http://youtu.be/5fTsCcUD8Kg"                                   | "5fTsCcUD8Kg" | false
        "http://youtu.be/5fTsC-UD8Kg"                                   | "5fTsC-UD8Kg" | false
        "http://youtu.be/5fTsC-UD8Kg?param=XX"                          | "5fTsC-UD8Kg" | false
        "http://youtube/5fTsC-UD8Kg?param=XX"                           | ""            | true
        "https://www.youtube.com/watch?v=5fTsCcUD8Kg"                   | "5fTsCcUD8Kg" | false
        "https://www.youtube.com/watch?v=5fTsCcUD8Kg&param=XX"          | "5fTsCcUD8Kg" | false
        "https://www.youtube.com/watch?param=XX&v=5fTsCcUD8Kg"          | "5fTsCcUD8Kg" | false
        "https://youtube.com/watch?v=5fTsCcUD8Kg"                       | "5fTsCcUD8Kg" | false
        "https://youtube.com/watch?v=5fTsCcUD8Kg?param=xx"              | "5fTsCcUD8Kg" | false
        "http://www.youtube.com/watch?v=5fTsCcUD8Kg"                    | "5fTsCcUD8Kg" | false
        "http://www.youtube.com/watch?v=5fTsCcUD8Kg&param=xx"           | "5fTsCcUD8Kg" | false
        "http://youtube.com/watch?v=5fTsCcUD8Kg"                        | "5fTsCcUD8Kg" | false
        "http://youtube.com/watch?v=5fTsCcUD8Kg&param=xx"               | "5fTsCcUD8Kg" | false
        "https://www.youtube.com/watch?v=5fTsCcUD8Kg&feature=youtu.be"  | "5fTsCcUD8Kg" | false
        "http://youtube.com/watch v=5fTsCcUD8Kg"                        | ""            | true
        ""                                                              | ""            | true
        "kkafuti"                                                       | ""            | true
        "https://www.youtube.com/shorts/J0iIQ629N2c"                    |"J0iIQ629N2c"  | false
        "thisdoesnotmatch"                                              |""             | true
        "seulement11"                                                   |""             | true
        "l_la5XiQJdk"                                                   |""             | true
        "http://www.youtube.com/watch?v=vpiMAaPTze8"                    |"vpiMAaPTze8"  | false
        "http://youtu.be/l_la5XiQJdk"                                   |"l_la5XiQJdk"  | false
        "http://youtu.be/NLqAF9hrVbY"                                   |"NLqAF9hrVbY"  | false
        "https://youtu.be/qT47KF5pvfw"                                  |"qT47KF5pvfw"  | false
        "https://youtu.be/zImHyTyYhM8?t=4s"                             |"zImHyTyYhM8"  | false
        "http://www.youtube.com/v/NLqAF9hrVbY?fs=1&hl=en_US"            |"NLqAF9hrVbY"  | false
        "http://www.youtube.com/watch?v=NLqAF9hrVbY"                    |"NLqAF9hrVbY"  | false
        "http://www.youtube.com/user/Scobleizer#p/u/1/1p3vcRhsYGo"      |"1p3vcRhsYGo"  | false
        "http://www.youtube.com/ytscreeningroom?v=NRHVzbJVx8I"          |"NRHVzbJVx8I"  | false
        "http://www.youtube.com/sandalsResorts#p/c/54B8C800269D7C1B/2/PPS-8DMrAn4" | "PPS-8DMrAn4" | false
        "http://gdata.youtube.com/feeds/api/videos/NLqAF9hrVbY"         |"NLqAF9hrVbY"  | false
        "http://www.youtube.com/watch?v=spDj54kf-vY&feature=g-vrec"     |"spDj54kf-vY"  | false
        "http://www.youtube.com/watch?v=spDj54kf-vY&feature=youtu.be"   |"spDj54kf-vY"  | false
        "http://www.youtube-nocookie.com/watch?v=spDj54kf-vY"           |"spDj54kf-vY"  | false
        "http://www.youtube.com/embed/spDj54kf-vY"                      |"spDj54kf-vY"  | false
        "https://www.youtube.com/embed/NLqAF9hrVbY"                     |"NLqAF9hrVbY"  | false
        "https://www.youtube.com/watch?v=MRl7cxSOXdU&feature=youtu.be"  |"MRl7cxSOXdU"  | false
        "https://www.youtube.com/watch?v=q07SQFmL4rM"                   |"q07SQFmL4rM"  | false
        "https://www.youtube.com/watch?time_continue=4&v=zImHyTyYhM8"   |"zImHyTyYhM8"  | false
        "http://www.youtube.com/embed/dQw4w9WgXcQ"                      |"dQw4w9WgXcQ"  | false
        "http://www.youtube.com/watch?v=dQw4w9WgXcQ"                    |"dQw4w9WgXcQ"  | false
        "http://www.youtube.com/?v=dQw4w9WgXcQ"                         |"dQw4w9WgXcQ"  | false
        "http://www.youtube.com/v/dQw4w9WgXcQ"                          |"dQw4w9WgXcQ"  | false
        "http://www.youtube.com/e/dQw4w9WgXcQ"                          |"dQw4w9WgXcQ"  | false
        "http://www.youtube.com/user/username#p/u/11/dQw4w9WgXcQ"       |"dQw4w9WgXcQ"  | false
        "http://www.youtube.com/sandalsResorts#p/c/54B8C800269D7C1B/2/PPS-8DMrAn4"|"PPS-8DMrAn4"  | false
        "http://www.youtube.com/watch?feature=player_embedded&v=dQw4w9Wg"|""  | true
        "http://www.youtube.com/?feature=player_embedded&v=dQw4w9WgXcQ" |"dQw4w9WgXcQ"  | false
        "https://www.youtube.com/watch?v=DFYRQ_zQ-gk&feature=featured"  |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/watch?v=DFYRQ_zQ-gk"                   |"DFYRQ_zQ-gk"  | false
        "http://www.youtube.com/watch?v=DFYRQ_zQ-gk"                    |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/watch?v=DFYRQ_zQ-gk"                           |"DFYRQ_zQ-gk"  | false
        "https://youtube.com/watch?v=DFYRQ_zQ-gk"                       |"DFYRQ_zQ-gk"  | false
        "http://youtube.com/watch?v=DFYRQ_zQ-gk"                        |"DFYRQ_zQ-gk"  | false
        "youtube.com/watch?v=DFYRQ_zQ-gk"                               |"DFYRQ_zQ-gk"  | false
        "http://m.youtube.com/watch?v=DFYRQ_zQ-gk"                      |"DFYRQ_zQ-gk"  | false
        "m.youtube.com/watch?v=DFYRQ_zQ-gk"                             |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"           |"DFYRQ_zQ-gk"  | false
        "http://www.youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"            |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"                   |"DFYRQ_zQ-gk"  | false
        "youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"                       |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/embed/DFYRQ_zQ-gk?autoplay=1"          |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/embed/DFYRQ_zQ-gk"                     |"DFYRQ_zQ-gk"  | false
        "http://www.youtube.com/embed/DFYRQ_zQ-gk"                      |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/embed/DFYRQ_zQ-gk"                             |"DFYRQ_zQ-gk"  | false
        "https://youtube.com/embed/DFYRQ_zQ-gk"                         |"DFYRQ_zQ-gk"  | false
        "http://youtube.com/embed/DFYRQ_zQ-gk"                          |"DFYRQ_zQ-gk"  | false
        "youtube.com/embed/DFYRQ_zQ-gk"                                 |"DFYRQ_zQ-gk"  | false
        "https://youtu.be/DFYRQ_zQ-gk?t=120"                            |"DFYRQ_zQ-gk"  | false
        "https://youtu.be/DFYRQ_zQ-gk"                                  |"DFYRQ_zQ-gk"  | false
        "http://youtu.be/DFYRQ_zQ-gk"                                   |"DFYRQ_zQ-gk"  | false
        "youtu.be/DFYRQ_zQ-gk"                                          |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/watch?v=DFYRQ_zQ-gk&feature=featured"  |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/watch?v=DFYRQ_zQ-gk"                   |"DFYRQ_zQ-gk"  | false
        "http://www.youtube.com/watch?v=DFYRQ_zQ-gk"                    |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/watch?v=DFYRQ_zQ-gk"                           |"DFYRQ_zQ-gk"  | false
        "https://youtube.com/watch?v=DFYRQ_zQ-gk"                       |"DFYRQ_zQ-gk"  | false
        "http://youtube.com/watch?v=DFYRQ_zQ-gk"                        |"DFYRQ_zQ-gk"  | false
        "youtube.com/watch?v=DFYRQ_zQ-gk"                               |"DFYRQ_zQ-gk"  | false
        "https://m.youtube.com/watch?v=DFYRQ_zQ-gk"                     |"DFYRQ_zQ-gk"  | false
        "http://m.youtube.com/watch?v=DFYRQ_zQ-gk"                      |"DFYRQ_zQ-gk"  | false
        "m.youtube.com/watch?v=DFYRQ_zQ-gk"                             |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"           |"DFYRQ_zQ-gk"  | false
        "http://www.youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"            |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"                   |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"                   |"DFYRQ_zQ-gk"  | false
        "youtube.com/v/DFYRQ_zQ-gk?fs=1&hl=en_US"                       |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/embed/DFYRQ_zQ-gk?autoplay=1"          |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/embed/DFYRQ_zQ-gk"                     |"DFYRQ_zQ-gk"  | false
        "http://www.youtube.com/embed/DFYRQ_zQ-gk"                      |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/embed/DFYRQ_zQ-gk"                             |"DFYRQ_zQ-gk"  | false
        "www.youtube.com/embed/DFYRQ_zQ-gk"                             |"DFYRQ_zQ-gk"  | false
        "https://youtube.com/embed/DFYRQ_zQ-gk"                         |"DFYRQ_zQ-gk"  | false
        "http://youtube.com/embed/DFYRQ_zQ-gk"                          |"DFYRQ_zQ-gk"  | false
        "youtube.com/embed/DFYRQ_zQ-gk"                                 |"DFYRQ_zQ-gk"  | false
        "youtube.com/embed/DFYRQ_zQ-gk"                                 |"DFYRQ_zQ-gk"  | false
        "https://youtu.be/DFYRQ_zQ-gk?t=120"                            |"DFYRQ_zQ-gk"  | false
        "https://youtu.be/DFYRQ_zQ-gk"                                  |"DFYRQ_zQ-gk"  | false
        "http://youtu.be/DFYRQ_zQ-gk"                                   |"DFYRQ_zQ-gk"  | false
        "youtu.be/DFYRQ_zQ-gk"                                          |"DFYRQ_zQ-gk"  | false
        "https://www.youtube.com/HamdiKickProduction?v=DFYRQ_zQ-gk"     |"DFYRQ_zQ-gk"  | false
    }


    @Unroll
    void "Test youtubeName decoder [youtubeUrl: #youtubeUrl]"(){
        given:"The possible youtube id"
        when:
        String ytbRes = YoutubeNameCodec.encode(youtubeUrl)
        then:
        ytbRes==youtubeUrlExpected
        where:
        youtubeUrl                                                      | youtubeUrlExpected
        "https://youtu.be/5fTsCcUD8Kg"                                  | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "https://www.youtube.com/watch?v=5fTsCcUD8Kg"                   | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "https://www.youtube.com/watch?v=5fTsCcUD8Kg&param=XX"          | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "https://www.youtube.com/watch?param=XX&v=5fTsCcUD8Kg"          | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "https://youtube.com/watch?v=5fTsCcUD8Kg"                       | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "https://youtube.com/watch?v=5fTsCcUD8Kg?param=xx"              | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "http://www.youtube.com/watch?v=5fTsCcUD8Kg"                    | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "http://www.youtube.com/watch?v=5fTsCcUD8Kg&param=xx"           | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "http://youtube.com/watch?v=5fTsCcUD8Kg"                        | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "http://youtube.com/watch?v=5fTsCcUD8Kg&param=xx"               | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "https://www.youtube.com/watch?v=5fTsCcUD8Kg&feature=youtu.be"  | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
        "5fTsCcUD8Kg"                                                   | "https://www.youtube.com/watch?v=5fTsCcUD8Kg"
    }

    @Unroll
    void "Test twitter encoder [twitterString: #twitterString]"(){
        given:"The twitterString"
        when:
        String twitterNickname = TwitterCodec.encode(twitterString)
        String twitterUrl = TwitterCodec.decode(twitterString)
        then:
        twitterNickname == twitter
        twitterUrl == url
        where:
        twitterString                       | twitter     | url
        "@nick-Name_23"                     | "@nick-name_23" | "https://twitter.com/nick-name_23"
        "nick-Name_23"                      | "@nick-name_23" | "https://twitter.com/nick-name_23"
        "http://twitter/nick-Name_23"       | "@nick-name_23" | "https://twitter.com/nick-name_23"
        "http://twitter/nick-Name_23 ?pp=kk"| "@nick-name_23" | "https://twitter.com/nick-name_23"
        "https://twitter/nick-Name_23"      | "@nick-name_23" | "https://twitter.com/nick-name_23"
        "https://twitter/nick-Name_23 "     | "@nick-name_23" | "https://twitter.com/nick-name_23"
        "http://XXXX/nick-Name_23"          | "@nick-name_23" | "https://twitter.com/nick-name_23"
        "https://XXXX/nick-Name_23"         | "@nick-name_23" | "https://twitter.com/nick-name_23"
        "httpNOT_VALID_URL/nick-Name_23 "   | "@nick-name_23" | "https://twitter.com/nick-name_23"
        " https://twitter.com/nick-Name_23" | "@nick-name_23" | "https://twitter.com/nick-name_23" //El primer espacio no es un espacio
        "    "                              | ""              | ""
    }


    @Unroll
    void "test TargetBlanck #orgString == #tranformedString"() {
        given:"The kuorumCodec"
        when:
        def res = TargetBlankCodec.encode(orgString)
        then:
        res == tranformedString
        where:
        orgString                               | tranformedString
        "<a href='http://hola.com'>hola</a>"    | "<a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>hola</a>"
        "<a href=\"http://hola.com\">hola</a>"  | "<a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>hola</a>"
        "<a href=\"http://hola.com\" target='_blank'>hola</a>"  | "<a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>hola</a>"
        "<a href=\"http://hola.com\" target='_blank' rel='nofollow'>hola</a>"  | "<a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>hola</a>"
        "<a href=\"http://hola.com\" target='_blank' rel='nofollow noopener noreferrer'>hola</a>"  | "<a href='http://hola.com' target='_blank' rel='nofollow noopener noreferrer'>hola</a>"
        "Nada"                                  | "Nada"
        "<p>Nada</p>"                           | "<p>Nada</p>"
    }


    @Unroll
    void "test encoding number #orgNumber == #reducedNumber"() {
        given:"The number"
        when:
        def res = ReducedPriceCodec.encode(orgNumber)
        then:
        res == reducedNumber
        where:
        orgNumber       | reducedNumber
        100             | "100"
        100000          | "100K"
        1000000         | "1M"
        2000000         | "2M"
        2500000         | "2,5M"
    }


    @Unroll
    void "Test hidden phone number #orgNumber -> #hiddenNumber"() {
        given:"The phone number"
        when:
        def res = HiddenPhoneCodec.encode(orgNumber)
        then:
        res == hiddenNumber
        where:
        orgNumber       | hiddenNumber
        "600123456"     | "******3456"
        "56"            | "****"
        ""              | ""
        null            | ""
    }

    @Unroll
    void "Test normalizing string #orgString -> #normalizedString"() {
        given:"The phone number"
        when:
        def res = NormalizedCodec.encode(orgString)
        then:
        res == normalizedString
        where:
        orgString          | normalizedString
        "Hola"             | "hola"
        "  Hola  "         | "hola"
        "  Hola.jpg  "     | "hola.jpg"
        "  Hola qué tal"   | "hola_que_tal"
        "Hola qué tal.png" | "hola_que_tal.png"
        ""                 | ""
        "    "             | ""
    }

    @Unroll
    void "Test S3Key #orgString -> #normalizedString"() {
        given: "The phone number"
        when:
        def res = AmazonS3KeyCodec.encode(orgString)
        then:
        res == normalizedString
        where:
        orgString                    | normalizedString
        "/key/1"                     | "key/1"
        "  key/1  "                  | "key/1"
        " https://domain.com/key/1 " | "key/1"
        "https://domain.com"         | ""
        "https//domain.com"          | "https//domain.com" // ERROR: DOn't modify
        ""                           | ""
        "    "                       | ""
    }
}
