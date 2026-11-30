package io.github.batutamonio.ginversiones.adapters

import android.view.View
import android.view.ViewGroup
import androidx.viewpager.widget.PagerAdapter
import io.github.batutamonio.ginversiones.activities.MainActivity
import io.github.batutamonio.ginversiones.databinding.FragmentInversionesBinding
import io.github.batutamonio.ginversiones.databinding.FragmentMovimientosBinding
import io.github.batutamonio.ginversiones.databinding.FragmentRentaBinding
import io.github.batutamonio.ginversiones.databinding.FragmentResumenBinding
import io.github.batutamonio.ginversiones.fragments.MyViewPagerFragment
import io.github.batutamonio.ginversiones.helpers.NUM_PESTANAS
import io.github.batutamonio.ginversiones.helpers.TAB_INVERSIONES
import io.github.batutamonio.ginversiones.helpers.TAB_MOVIMIENTOS
import io.github.batutamonio.ginversiones.helpers.TAB_RESUMEN
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor

class ViewPagerAdapter(private val activity: MainActivity) : PagerAdapter() {
    private val fragmentos = HashMap<Int, MyViewPagerFragment>()

    override fun instantiateItem(container: ViewGroup, position: Int): Any {
        val inflater = activity.layoutInflater
        val fragmento: MyViewPagerFragment = when (position) {
            TAB_RESUMEN -> FragmentResumenBinding.inflate(inflater, container, false).root
            TAB_INVERSIONES -> FragmentInversionesBinding.inflate(inflater, container, false).root
            TAB_MOVIMIENTOS -> FragmentMovimientosBinding.inflate(inflater, container, false).root
            else -> FragmentRentaBinding.inflate(inflater, container, false).root
        }
        fragmentos[position] = fragmento
        container.addView(fragmento)
        fragmento.setupColors(activity.getProperTextColor(), activity.getProperPrimaryColor())
        fragmento.mostrar(activity.datos)
        return fragmento
    }

    override fun destroyItem(container: ViewGroup, position: Int, item: Any) {
        fragmentos.remove(position)
        container.removeView(item as View)
    }

    override fun getCount() = NUM_PESTANAS

    override fun isViewFromObject(view: View, item: Any) = view == item

    fun todos(): Collection<MyViewPagerFragment> = fragmentos.values

    fun en(posicion: Int) = fragmentos[posicion]
}
