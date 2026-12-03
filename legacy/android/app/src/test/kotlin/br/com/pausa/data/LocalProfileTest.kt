package br.com.pausa.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.pausa.core.Profile
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34], application=android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class LocalProfileTest {
    private lateinit var db: PausaDatabase
    private lateinit var repo: StudyRepository
    @Before fun setup() = runBlocking {
        val c=ApplicationProvider.getApplicationContext<Context>()
        db=Room.inMemoryDatabaseBuilder(c,PausaDatabase::class.java).build()
        val bank=QuestionBank.load(c)
        repo=StudyRepository(db,bank,course=CourseBank.load(c,bank));repo.initialize()
    }
    @After fun close() {db.close()}
    @Test fun `identity and preferences persist across modes and demo reset`() = runBlocking {
        val style = AvatarStyle("think", AvatarColor.VIOLET, AvatarAccessory.BRACELET, AvatarHand.LEFT)
        repo.saveLocalProfile("  Marina  ",style)
        repo.setPreferences("REVIEW_WEEK",true,false,false)
        repo.completeOnboarding()
        repo.switchProfile(Profile.NORMAL);repo.switchProfile(Profile.DEMO);repo.resetDemo()
        val s=repo.snapshot.value!!.settings
        assertEquals("Marina",s.displayName);assertEquals("think",s.avatar)
        assertEquals(style,s.avatarStyle)
        assertEquals("REVIEW_WEEK",s.goal);assertTrue(s.reduceMotion)
        assertFalse(s.offerListening);assertFalse(s.offerSpeaking);assertTrue(s.onboardingCompleted)
        assertEquals(s,db.dao().settings())
    }
    @Test fun `invalid customization is rejected without changing saved identity`() = runBlocking {
        repo.saveLocalProfile("Ana","wave")
        assertTrue(runCatching {repo.saveLocalProfile("x".repeat(41),"wave")}.isFailure)
        assertTrue(runCatching {repo.saveLocalProfile("Ana","remote-url")}.isFailure)
        assertTrue(runCatching {repo.setPreferences("INVALID",false,true,true)}.isFailure)
        assertEquals("Ana",repo.snapshot.value!!.settings.displayName)
    }
    @Test fun `clear local data clears identity and preferences too`() = runBlocking {
        repo.saveLocalProfile("Ana",AvatarStyle("correct",AvatarColor.MINT,AvatarAccessory.STAR,AvatarHand.LEFT))
        repo.setPreferences("UNIT_WEEK",true,false,false)
        repo.clearData()
        val s=repo.snapshot.value!!.settings
        assertEquals("",s.displayName);assertEquals("wave",s.avatar);assertEquals("DAILY",s.goal)
        assertEquals(AvatarStyle(),s.avatarStyle)
        assertFalse(s.reduceMotion);assertTrue(s.offerListening);assertTrue(s.offerSpeaking)
    }
}
